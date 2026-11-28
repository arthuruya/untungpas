#!/bin/sh
# Builds app/src/main/assets/hpp.db (schema + Data contoh) with sqlite3.
set -eu
cd "$(dirname "$0")"
tujuan=../app/src/main/assets/hpp.db
sementara=$(mktemp -d)
trap 'rm -rf "$sementara"' EXIT

cat schema.sql seed.sql | sqlite3 -bail "$sementara/hpp.db"

salah=$(sqlite3 "$sementara/hpp.db" 'PRAGMA foreign_key_check;')
[ -z "$salah" ] || { echo "Foreign key rusak: $salah" >&2; exit 1; }
[ "$(sqlite3 "$sementara/hpp.db" 'PRAGMA integrity_check;')" = ok ] || { echo "Database rusak" >&2; exit 1; }

mkdir -p "$(dirname "$tujuan")"
mv "$sementara/hpp.db" "$tujuan"
echo "Selesai: app/src/main/assets/hpp.db"
