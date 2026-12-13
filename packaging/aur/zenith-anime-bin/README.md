# AUR Package: `zenith-anime-bin`

Prebuilt binary AUR package for **Zenith** (x86_64) sourced from GitHub Releases.

## Publishing / Updating on AUR

```bash
# 1. Clone the AUR repository (once)
git clone ssh://aur@aur.archlinux.org/zenith-anime-bin.git /tmp/aur-zenith-anime-bin

# 2. Copy PKGBUILD and regenerate .SRCINFO
cp PKGBUILD /tmp/aur-zenith-anime-bin/
cd /tmp/aur-zenith-anime-bin
makepkg --printsrcinfo > .SRCINFO

# 3. Verify package builds locally (optional)
makepkg -si

# 4. Commit and push to AUR
git add PKGBUILD .SRCINFO
git commit -m "Update zenith-anime-bin to 0.3.0"
git push origin master
```
