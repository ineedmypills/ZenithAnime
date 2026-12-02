#import <AppKit/AppKit.h>
#import <Foundation/Foundation.h>
#import <MediaPlayer/MediaPlayer.h>
#import <dispatch/dispatch.h>
#import <pthread.h>
#include <stdint.h>

typedef void (*zenith_media_command_callback)(int command, double value);

enum {
    ZENITH_CMD_PLAY = 0,
    ZENITH_CMD_PAUSE = 1,
    ZENITH_CMD_TOGGLE = 2,
    ZENITH_CMD_STOP = 3,
    ZENITH_CMD_SEEK_TO = 4,
    ZENITH_CMD_SEEK_BY = 5,
    ZENITH_CMD_NEXT = 6,
    ZENITH_CMD_PREVIOUS = 7,
};

enum {
    ZENITH_STATUS_PLAYING = 2,
    ZENITH_STATUS_PAUSED = 3,
};

@interface ZenithMediaContext : NSObject
@property(nonatomic, assign) zenith_media_command_callback callback;
@property(nonatomic, strong) NSMutableArray<NSDictionary *> *targets;
@property(nonatomic, strong) NSMutableDictionary *nowPlayingInfo;
@property(nonatomic, assign) BOOL active;
@end

@implementation ZenithMediaContext
@end

static void zenith_on_main(dispatch_block_t block) {
    if (pthread_main_np() != 0) {
        block();
    } else {
        dispatch_sync(dispatch_get_main_queue(), block);
    }
}

static NSString *zenith_nsstring(const char *value) {
    return value == NULL ? nil : [NSString stringWithUTF8String:value];
}

static void zenith_add_command(
    ZenithMediaContext *context,
    MPRemoteCommand *command,
    int command_id,
    double (^value_provider)(MPRemoteCommandEvent *event)
) {
    __weak ZenithMediaContext *weak_context = context;
    id token = [command addTargetWithHandler:^MPRemoteCommandHandlerStatus(MPRemoteCommandEvent *event) {
        ZenithMediaContext *strong_context = weak_context;
        if (strong_context == nil || strong_context.callback == NULL) {
            return MPRemoteCommandHandlerStatusCommandFailed;
        }
        double value = value_provider == nil ? 0.0 : value_provider(event);
        strong_context.callback(command_id, value);
        return MPRemoteCommandHandlerStatusSuccess;
    }];
    [context.targets addObject:@{ @"command": command, @"token": token }];
}

void *zenith_media_create(zenith_media_command_callback callback) {
    __block ZenithMediaContext *context = nil;
    zenith_on_main(^{
        context = [[ZenithMediaContext alloc] init];
        context.callback = callback;
        context.active = YES;
        context.targets = [NSMutableArray array];
        context.nowPlayingInfo = [NSMutableDictionary dictionary];

        MPRemoteCommandCenter *center = [MPRemoteCommandCenter sharedCommandCenter];
        zenith_add_command(context, center.playCommand, ZENITH_CMD_PLAY, nil);
        zenith_add_command(context, center.pauseCommand, ZENITH_CMD_PAUSE, nil);
        zenith_add_command(context, center.togglePlayPauseCommand, ZENITH_CMD_TOGGLE, nil);
        zenith_add_command(context, center.stopCommand, ZENITH_CMD_STOP, nil);
        zenith_add_command(context, center.nextTrackCommand, ZENITH_CMD_NEXT, nil);
        zenith_add_command(context, center.previousTrackCommand, ZENITH_CMD_PREVIOUS, nil);
        center.skipForwardCommand.preferredIntervals = @[ @10.0 ];
        center.skipBackwardCommand.preferredIntervals = @[ @10.0 ];
        zenith_add_command(
            context,
            center.skipForwardCommand,
            ZENITH_CMD_SEEK_BY,
            ^double(MPRemoteCommandEvent *event) {
                return [(MPSkipIntervalCommandEvent *) event interval] * 1000.0;
            }
        );
        zenith_add_command(
            context,
            center.skipBackwardCommand,
            ZENITH_CMD_SEEK_BY,
            ^double(MPRemoteCommandEvent *event) {
                return -[(MPSkipIntervalCommandEvent *) event interval] * 1000.0;
            }
        );
        zenith_add_command(
            context,
            center.changePlaybackPositionCommand,
            ZENITH_CMD_SEEK_TO,
            ^double(MPRemoteCommandEvent *event) {
                return [(MPChangePlaybackPositionCommandEvent *) event positionTime] * 1000.0;
            }
        );
    });
    return (__bridge_retained void *) context;
}

void zenith_media_destroy(void *raw_context) {
    if (raw_context == NULL) return;
    ZenithMediaContext *context = (__bridge_transfer ZenithMediaContext *) raw_context;
    zenith_on_main(^{
        for (NSDictionary *entry in context.targets) {
            [(MPRemoteCommand *) entry[@"command"] removeTarget:entry[@"token"]];
        }
        [context.targets removeAllObjects];
        context.active = NO;
        [MPNowPlayingInfoCenter defaultCenter].nowPlayingInfo = nil;
        if (@available(macOS 10.12.2, *)) {
            [MPNowPlayingInfoCenter defaultCenter].playbackState = MPNowPlayingPlaybackStateStopped;
        }
    });
}

void zenith_media_update_metadata(
    void *raw_context,
    const char *title,
    const char *subtitle
) {
    if (raw_context == NULL) return;
    ZenithMediaContext *context = (__bridge ZenithMediaContext *) raw_context;
    NSString *nsTitle = zenith_nsstring(title);
    NSString *nsSubtitle = zenith_nsstring(subtitle);
    zenith_on_main(^{
        if (!context.active) return;
        [context.nowPlayingInfo removeAllObjects];
        if (nsTitle != nil) context.nowPlayingInfo[MPMediaItemPropertyTitle] = nsTitle;
        if (nsSubtitle != nil) context.nowPlayingInfo[MPMediaItemPropertyArtist] = nsSubtitle;
        [MPNowPlayingInfoCenter defaultCenter].nowPlayingInfo = [context.nowPlayingInfo copy];
    });
}

void zenith_media_update_state(
    void *raw_context,
    int status,
    int64_t position_ms,
    int64_t duration_ms,
    double speed,
    int64_t command_mask
) {
    if (raw_context == NULL) return;
    ZenithMediaContext *context = (__bridge ZenithMediaContext *) raw_context;
    zenith_on_main(^{
        if (!context.active) return;
        MPRemoteCommandCenter *center = [MPRemoteCommandCenter sharedCommandCenter];
        center.playCommand.enabled = (command_mask & (1LL << ZENITH_CMD_PLAY)) != 0;
        center.pauseCommand.enabled = (command_mask & (1LL << ZENITH_CMD_PAUSE)) != 0;
        center.nextTrackCommand.enabled = (command_mask & (1LL << ZENITH_CMD_NEXT)) != 0;
        center.previousTrackCommand.enabled = (command_mask & (1LL << ZENITH_CMD_PREVIOUS)) != 0;

        context.nowPlayingInfo[MPNowPlayingInfoPropertyElapsedPlaybackTime] = @(MAX(0, position_ms) / 1000.0);
        if (duration_ms > 0) {
            context.nowPlayingInfo[MPMediaItemPropertyPlaybackDuration] = @(duration_ms / 1000.0);
        }
        context.nowPlayingInfo[MPNowPlayingInfoPropertyPlaybackRate] =
            @(status == ZENITH_STATUS_PLAYING ? speed : 0.0);
        [MPNowPlayingInfoCenter defaultCenter].nowPlayingInfo = [context.nowPlayingInfo copy];
        if (@available(macOS 10.12.2, *)) {
            [MPNowPlayingInfoCenter defaultCenter].playbackState =
                status == ZENITH_STATUS_PLAYING
                    ? MPNowPlayingPlaybackStatePlaying
                    : (status == ZENITH_STATUS_PAUSED ? MPNowPlayingPlaybackStatePaused : MPNowPlayingPlaybackStateStopped);
        }
    });
}
