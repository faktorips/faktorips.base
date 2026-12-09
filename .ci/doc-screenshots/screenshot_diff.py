#!/usr/bin/env python3
"""
Compares generated documentation screenshots with the images in a documentation repository
and writes the relative paths of the changed images to a list file.

The generated images use the folder layout of the documentation repository, so
<generated>/<relative path> is compared with <doc-repo>/<images-subpath>/<relative path>.

An image counts as changed if it is new, if its size differs, or if more than --min-pixels pixels
differ by more than --pixel-tolerance in at least one RGB channel. (A mean over the whole image
would hide e.g. a replaced 16x16 icon in a 1280x1000 screenshot.)

Parts of an image that differ from run to run without a change of the documentation (the date of the
day, the run time of a test, the status bar) are listed per image in volatile-regions.json
(--volatile-regions): the rectangles [x, y, width, height] are ignored in both images.

Requirements: pip3 install --user Pillow numpy

Usage:
    python3 .ci/doc-screenshots/screenshot_diff.py \\
        --generated target/doc-screenshots/tutorial \\
        --doc-repo ../faktorips.tutorial.asciidoc \\
        --images-subpath src/main/jbake/assets/images/content \\
        [--diff-output target/screenshot-diffs]

Exit code: 0 = nothing changed, 1 = changes found, 2 = error. Self test: --self-test
"""
import argparse
import json
import sys
import tempfile
from pathlib import Path

try:
    import numpy as np
    from PIL import Image
except ImportError:
    print("Missing packages, please install: pip install --user Pillow numpy", file=sys.stderr)
    sys.exit(2)

DEFAULT_PIXEL_TOLERANCE = 16
DEFAULT_MIN_PIXELS = 20


def compare_images(old_path, new_path, pixel_tolerance=DEFAULT_PIXEL_TOLERANCE,
                   min_pixels=DEFAULT_MIN_PIXELS, ignore=()):
    """Returns (changed, number of differing pixels or None if the size differs, diff image or None).

    ignore: rectangles (x, y, width, height) that are not compared."""
    old = Image.open(old_path).convert("RGB")
    new = Image.open(new_path).convert("RGB")
    if old.size != new.size:
        return True, None, None
    delta = np.abs(np.asarray(old, dtype=np.int16) - np.asarray(new, dtype=np.int16))
    differing = delta.max(axis=2) > pixel_tolerance
    for x, y, width, height in ignore:
        differing[y:y + height, x:x + width] = False
    count = int(differing.sum())
    if count <= min_pixels:
        return False, count, None
    # white background, differing pixels in red, so that even a single icon is easy to find
    diff = np.full(differing.shape + (3,), 255, dtype=np.uint8)
    diff[differing] = (255, 0, 0)
    return True, count, Image.fromarray(diff)


def load_volatile_regions(path):
    """The regions per image (relative path with /) from the json file; keys starting with _ are comments."""
    if path is None or not Path(path).is_file():
        return {}
    with open(path, encoding="utf-8") as file:
        data = json.load(file)
    return {name: [tuple(rectangle) for rectangle in rectangles]
            for name, rectangles in data.items() if not name.startswith("_")}


def find_changes(generated_dir, images_dir, diff_dir, pixel_tolerance, min_pixels, volatile=None):
    volatile = volatile or {}
    changed = []
    pngs = sorted(generated_dir.rglob("*.png"))
    for new_png in pngs:
        relative = new_png.relative_to(generated_dir)
        existing = images_dir / relative
        if not existing.exists():
            print(f"  NEW      : {relative}")
            changed.append(relative.as_posix())
            continue
        is_changed, count, diff_img = compare_images(existing, new_png, pixel_tolerance, min_pixels,
                                                     volatile.get(relative.as_posix(), ()))
        if not is_changed:
            print(f"  OK       ({count} px): {relative}")
            continue
        diff_dir.mkdir(parents=True, exist_ok=True)
        diff_path = diff_dir / relative
        diff_path.parent.mkdir(parents=True, exist_ok=True)
        if diff_img is None:
            print(f"  CHANGED  (size differs): {relative}")
            # no pixel diff possible, store the new image next to the diffs instead
            Image.open(new_png).save(diff_path)
        else:
            print(f"  CHANGED  ({count} px): {relative}  ->  {diff_path}")
            diff_img.save(diff_path)
        changed.append(relative.as_posix())
    print()
    print(f"Total: {len(changed)} of {len(pngs)} changed")
    return changed, len(pngs)


def self_test():
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        base = Image.new("RGB", (400, 300), (240, 240, 240))
        base.save(tmp / "a.png")
        base.save(tmp / "a_identical.png")
        icon = base.copy()
        icon.paste((200, 30, 30), (10, 10, 26, 26))           # a 16x16 icon
        icon.save(tmp / "a_icon.png")
        noise = base.copy()
        noise.putpixel((5, 5), (255, 255, 255))               # anti aliasing noise: below tolerance
        noise.putpixel((6, 6), (250, 250, 250))
        noise.save(tmp / "a_noise.png")
        Image.new("RGB", (401, 300), (240, 240, 240)).save(tmp / "a_size.png")

        assert compare_images(tmp / "a.png", tmp / "a_identical.png")[0] is False, "identical images"
        assert compare_images(tmp / "a.png", tmp / "a_noise.png")[0] is False, "noise"
        changed, count, diff = compare_images(tmp / "a.png", tmp / "a_icon.png")
        assert changed and count == 256 and diff is not None, "icon"
        assert compare_images(tmp / "a.png", tmp / "a_size.png")[0] is True, "size"
        # a changed date in a volatile region is ignored, a change outside of it still counts
        date = base.copy()
        date.paste((10, 10, 10), (100, 50, 140, 62))
        date.save(tmp / "a_date.png")
        assert compare_images(tmp / "a.png", tmp / "a_date.png")[0] is True, "date without region"
        assert compare_images(tmp / "a.png", tmp / "a_date.png", ignore=[(96, 46, 50, 20)])[0] is False, "date region"
        both = date.copy()
        both.paste((200, 30, 30), (10, 10, 26, 26))
        both.save(tmp / "a_date_icon.png")
        assert compare_images(tmp / "a.png", tmp / "a_date_icon.png", ignore=[(96, 46, 50, 20)])[0] is True, "icon"
        regions = tmp / "regions.json"
        regions.write_text('{"_comment": "x", "a.png": [[96, 46, 50, 20]]}')
        assert load_volatile_regions(regions) == {"a.png": [(96, 46, 50, 20)]}, "json"
    print("self test OK")


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--self-test', action='store_true', help='run the built-in test and exit')
    parser.add_argument('--generated', help='directory with the generated screenshots')
    parser.add_argument('--doc-repo', help='root of the checked out documentation repository')
    parser.add_argument('--images-subpath',
                        help='folder with the images in the documentation repository, '
                             'e.g. src/main/jbake/assets/images/content')
    parser.add_argument('--pixel-tolerance', type=int, default=DEFAULT_PIXEL_TOLERANCE,
                        help=f'max. difference per RGB channel that is ignored (default: {DEFAULT_PIXEL_TOLERANCE})')
    parser.add_argument('--min-pixels', type=int, default=DEFAULT_MIN_PIXELS,
                        help=f'number of pixels that may exceed the tolerance (default: {DEFAULT_MIN_PIXELS})')
    parser.add_argument('--volatile-regions', default=str(Path(__file__).with_name('volatile-regions.json')),
                        help='json file with the regions per image that are not compared '
                             '(default: volatile-regions.json next to this script)')
    parser.add_argument('--diff-output', default='target/screenshot-diffs',
                        help='directory for the diff images and changed-screenshots.txt')
    args = parser.parse_args()

    if args.self_test:
        self_test()
        return
    for required in ('generated', 'doc_repo', 'images_subpath'):
        if getattr(args, required) is None:
            parser.error(f"--{required.replace('_', '-')} is required")

    generated_dir = Path(args.generated)
    images_dir = Path(args.doc_repo) / args.images_subpath
    diff_dir = Path(args.diff_output)
    for directory in (generated_dir, images_dir):
        if not directory.is_dir():
            print(f"Error: {directory} does not exist", file=sys.stderr)
            sys.exit(2)

    changed, total = find_changes(generated_dir, images_dir, diff_dir, args.pixel_tolerance, args.min_pixels,
                                  load_volatile_regions(args.volatile_regions))
    if total == 0:
        print(f"Error: no png files found in {generated_dir}", file=sys.stderr)
        sys.exit(2)
    if changed:
        diff_dir.mkdir(parents=True, exist_ok=True)
        changed_list = diff_dir / "changed-screenshots.txt"
        changed_list.write_text("\n".join(changed) + "\n")
        print(f"List: {changed_list}")
        sys.exit(1)


if __name__ == '__main__':
    main()
