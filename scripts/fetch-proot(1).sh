#!/usr/bin/env bash
# Packages PRoot (GPL-2.0, built by Termux) as native libraries for arm64.
set -euo pipefail
cd "$(dirname "$0")/.."
repo=https://packages.termux.dev/apt/termux-main
out=app/src/main/jniLibs/arm64-v8a
tmp=$(mktemp -d); mkdir -p "$out"
curl -fsSL "$repo/dists/stable/main/binary-aarch64/Packages" -o "$tmp/Packages"
for pkg in proot libtalloc libandroid-shmem; do
  read -r file sum < <(awk -v p="$pkg" 'BEGIN{RS="";FS="\n"} $1=="Package: "p {for(i=1;i<=NF;i++){split($i,a,": "); if(a[1]=="Filename")f=a[2]; if(a[1]=="SHA256")s=a[2]} print f, s}' "$tmp/Packages")
  curl -fsSL "$repo/$file" -o "$tmp/$pkg.deb"
  echo "$sum  $tmp/$pkg.deb" | sha256sum -c -
  dpkg-deb -x "$tmp/$pkg.deb" "$tmp/root"
done
usr="$tmp/root/data/data/com.termux/files/usr"
cp "$usr/bin/proot" "$out/libproot.so"
cp "$usr/libexec/proot/loader" "$out/libproot_loader.so"
cp -L "$usr/lib/libtalloc.so.2" "$out/libtalloc.so"
cp "$usr/lib/libandroid-shmem.so" "$out/"
patchelf --replace-needed libtalloc.so.2 libtalloc.so "$out/libproot.so"
# Fail the build if any dependency is neither bundled nor part of Android.
for bin in "$out"/*.so; do
  for need in $(patchelf --print-needed "$bin"); do
    case $need in libc.so|libm.so|libdl.so|liblog.so) ;; *) test -f "$out/$need" || { echo "Missing $need" >&2; exit 1; } ;; esac
  done
done
