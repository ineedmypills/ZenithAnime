#define NOMINMAX
#include <Windows.h>
#include <roapi.h>
#include <winrt/Windows.Foundation.h>
#include <winrt/Windows.Media.h>
#include <winrt/Windows.Media.Playback.h>
#include <winrt/base.h>

#include <condition_variable>
#include <cstdint>
#include <functional>
#include <future>
#include <memory>
#include <mutex>
#include <queue>
#include <string>
#include <thread>

using namespace winrt;
using namespace winrt::Windows::Foundation;
using namespace winrt::Windows::Media;
using namespace winrt::Windows::Media::Playback;

using media_command_callback = void (*)(int command, double value);

enum command_id {
    command_play = 0,
    command_pause = 1,
    command_toggle = 2,
    command_stop = 3,
    command_seek_to = 4,
    command_seek_by = 5,
    command_next = 6,
    command_previous = 7,
};

enum playback_status {
    status_playing = 2,
    status_paused = 3,
};

struct callback_state {
    std::mutex mutex;
    media_command_callback callback = nullptr;
    bool active = true;
};

struct media_context {
    std::shared_ptr<callback_state> callbacks;
    std::thread worker;
    std::thread::id worker_id;
    std::mutex mutex;
    std::condition_variable condition;
    std::queue<std::function<void()>> tasks;
    bool stopping = false;
    MediaPlayer player{nullptr};
    SystemMediaTransportControls controls{nullptr};
    event_token button_token{};
    event_token position_token{};
};

static std::wstring utf8_string(const char *value) {
    return value == nullptr ? std::wstring{} : to_hstring(std::string(value)).c_str();
}

template <typename Function>
static void run_sync(media_context *context, Function &&function) {
    if (std::this_thread::get_id() == context->worker_id) {
        try { function(); } catch (...) {}
        return;
    }
    auto task = std::make_shared<std::packaged_task<void()>>(std::forward<Function>(function));
    auto completion = task->get_future();
    {
        std::lock_guard lock(context->mutex);
        if (context->stopping) return;
        context->tasks.emplace([task] { (*task)(); });
    }
    context->condition.notify_one();
    try { completion.get(); } catch (...) {}
}

static void invoke(std::shared_ptr<callback_state> const &state, int command, double value = 0.0) {
    media_command_callback cb = nullptr;
    {
        std::lock_guard lock(state->mutex);
        if (state->active) cb = state->callback;
    }
    if (cb != nullptr) cb(command, value);
}

static void initialize_controls(media_context *context) {
    context->player = MediaPlayer();
    context->player.CommandManager().IsEnabled(false);
    context->controls = context->player.SystemMediaTransportControls();
    context->controls.IsEnabled(true);
    auto callbacks = context->callbacks;

    context->button_token = context->controls.ButtonPressed(
        [callbacks](auto const &, SystemMediaTransportControlsButtonPressedEventArgs const &event) {
            switch (event.Button()) {
                case SystemMediaTransportControlsButton::Play: invoke(callbacks, command_play); break;
                case SystemMediaTransportControlsButton::Pause: invoke(callbacks, command_pause); break;
                case SystemMediaTransportControlsButton::Stop: invoke(callbacks, command_stop); break;
                case SystemMediaTransportControlsButton::Next: invoke(callbacks, command_next); break;
                case SystemMediaTransportControlsButton::Previous: invoke(callbacks, command_previous); break;
                case SystemMediaTransportControlsButton::FastForward: invoke(callbacks, command_seek_by, 10'000.0); break;
                case SystemMediaTransportControlsButton::Rewind: invoke(callbacks, command_seek_by, -10'000.0); break;
                default: break;
            }
        });

    context->position_token = context->controls.PlaybackPositionChangeRequested(
        [callbacks](auto const &, PlaybackPositionChangeRequestedEventArgs const &event) {
            auto millis = std::chrono::duration_cast<std::chrono::milliseconds>(event.RequestedPlaybackPosition()).count();
            invoke(callbacks, command_seek_to, static_cast<double>(millis));
        });
}

extern "C" {
__declspec(dllexport) void *zenith_media_create(media_command_callback callback) {
    auto *context = new media_context();
    context->callbacks = std::make_shared<callback_state>();
    context->callbacks->callback = callback;

    std::promise<bool> ready;
    auto ready_future = ready.get_future();
    context->worker = std::thread([context, &ready] {
        context->worker_id = std::this_thread::get_id();
        bool com_init = false;
        try {
            init_apartment(apartment_type::multi_threaded);
            com_init = true;
            initialize_controls(context);
            ready.set_value(true);
        } catch (...) {
            ready.set_value(false);
        }
        while (true) {
            std::function<void()> task;
            {
                std::unique_lock lock(context->mutex);
                context->condition.wait(lock, [context] { return context->stopping || !context->tasks.empty(); });
                if (context->stopping && context->tasks.empty()) break;
                task = std::move(context->tasks.front());
                context->tasks.pop();
            }
            try { task(); } catch (...) {}
        }
        if (com_init) uninit_apartment();
    });
    if (!ready_future.get()) {
        {
            std::lock_guard lock(context->mutex);
            context->stopping = true;
        }
        context->condition.notify_one();
        if (context->worker.joinable()) context->worker.join();
        delete context;
        return nullptr;
    }
    return context;
}

__declspec(dllexport) void zenith_media_destroy(void *raw_context) {
    if (raw_context == nullptr) return;
    auto *context = static_cast<media_context *>(raw_context);
    {
        std::lock_guard lock(context->callbacks->mutex);
        context->callbacks->active = false;
        context->callbacks->callback = nullptr;
    }
    run_sync(context, [context] {
        if (context->controls != nullptr) {
            context->controls.ButtonPressed(context->button_token);
            context->controls.PlaybackPositionChangeRequested(context->position_token);
            context->controls.IsEnabled(false);
            context->controls = nullptr;
        }
        if (context->player != nullptr) {
            context->player.Close();
            context->player = nullptr;
        }
    });
    {
        std::lock_guard lock(context->mutex);
        context->stopping = true;
    }
    context->condition.notify_one();
    if (context->worker.joinable()) context->worker.join();
    delete context;
}

__declspec(dllexport) void zenith_media_update_metadata(void *raw_context, const char *title, const char *subtitle) {
    if (raw_context == nullptr) return;
    auto *context = static_cast<media_context *>(raw_context);
    std::wstring wtitle = utf8_string(title);
    std::wstring wsub = utf8_string(subtitle);
    run_sync(context, [context, wtitle, wsub] {
        if (context->controls == nullptr) return;
        auto updater = context->controls.DisplayUpdater();
        updater.Type(MediaPlaybackType::Video);
        updater.VideoProperties().Title(wtitle);
        updater.VideoProperties().Subtitle(wsub);
        updater.Update();
    });
}

__declspec(dllexport) void zenith_media_update_state(
    void *raw_context,
    int status,
    int64_t position_ms,
    int64_t duration_ms,
    double speed,
    int64_t command_mask
) {
    if (raw_context == nullptr) return;
    auto *context = static_cast<media_context *>(raw_context);
    run_sync(context, [context, status, position_ms, duration_ms, speed, command_mask] {
        if (context->controls == nullptr) return;
        context->controls.IsPlayEnabled((command_mask & (1LL << command_play)) != 0);
        context->controls.IsPauseEnabled((command_mask & (1LL << command_pause)) != 0);
        context->controls.IsNextEnabled((command_mask & (1LL << command_next)) != 0);
        context->controls.IsPreviousEnabled((command_mask & (1LL << command_previous)) != 0);
        context->controls.IsStopEnabled(true);
        context->controls.PlaybackRate(speed);
        context->controls.PlaybackStatus(
            status == status_playing ? MediaPlaybackStatus::Playing
            : (status == status_paused ? MediaPlaybackStatus::Paused : MediaPlaybackStatus::Stopped)
        );
        SystemMediaTransportControlsTimelineProperties timeline;
        timeline.StartTime(TimeSpan{0});
        timeline.MinSeekTime(TimeSpan{0});
        timeline.Position(std::chrono::milliseconds(position_ms > 0 ? position_ms : 0));
        timeline.EndTime(std::chrono::milliseconds(duration_ms > 0 ? duration_ms : 0));
        timeline.MaxSeekTime(std::chrono::milliseconds(duration_ms > 0 ? duration_ms : 0));
        context->controls.UpdateTimelineProperties(timeline);
    });
}
}
