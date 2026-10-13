#!/bin/bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "${script_dir}/../.." && pwd)"
generated_copy="$(mktemp)"
trap 'rm -f -- "${generated_copy}"' EXIT

module_cache="${TMPDIR:-/tmp}/bookclub-swift-module-cache"
mkdir -p "${module_cache}"

SWIFT_MODULECACHE_PATH="${module_cache}" \
CLANG_MODULE_CACHE_PATH="${module_cache}" \
swift "${script_dir}/export-ios-copy.swift" \
    "${repo_root}/app-ios/Bookclub/BookclubCopy.swift" \
    "${generated_copy}"

if ! cmp -s "${generated_copy}" "${repo_root}/fixtures/product/copy-catalog.json"; then
    echo "The generated iOS copy catalog is stale:" >&2
    diff -u "${repo_root}/fixtures/product/copy-catalog.json" "${generated_copy}" || true
    exit 1
fi

python3 "${script_dir}/check_product_parity.py"
