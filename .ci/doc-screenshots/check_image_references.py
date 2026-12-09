#!/usr/bin/env python3
"""
Compares the generated documentation screenshots with the images the documentation text uses.

* Generated but not referenced: the image was renamed or removed in the documentation (or the file name in
  TutorialLanguage.java is wrong). The job would upload a new, unused image. Exit code 1.
* Referenced but not generated (only for the images folders that have generated images, i.e. the parts of the
  tutorial that are automated): the images that are still taken by hand, and the images that the tests
  forgot. Printed as the list of what is left to do, exit code 0 unless --fail-on-missing is given.

The images of a page are found via `image::{images-folder}<name>.png` / `image:{images-folder}<name>.png` and the
attribute `:images-folder: {images}<folder>/` of the page.

Usage:
    python3 .ci/doc-screenshots/check_image_references.py \\
        --generated target/doc-screenshots/tutorial \\
        --doc-repo ../faktorips.tutorial.asciidoc \\
        [--content-subpath src/main/jbake/content] [--fail-on-missing]

Exit code: 0 = ok, 1 = findings, 2 = error. Self test: --self-test
"""
import argparse
import re
import sys
import tempfile
from collections import defaultdict
from pathlib import Path

FOLDER_ATTRIBUTE = re.compile(r'^:images-folder:\s*\{images\}(\S+?)/?\s*$', re.MULTILINE)
IMAGE_USE = re.compile(r'image::?\{images-folder\}([^\[\s]+?)\.png')


def referenced_images(content_dir):
    """The images used by the pages: a set of 'folder/name'."""
    used = set()
    for page in sorted(content_dir.rglob('*.adoc')):
        text = page.read_text(encoding='utf-8')
        folder = FOLDER_ATTRIBUTE.search(text)
        if folder is None:
            continue
        for name in IMAGE_USE.findall(text):
            used.add(f'{folder.group(1)}/{name}')
    return used


def generated_images(generated_dir):
    return {png.relative_to(generated_dir).with_suffix('').as_posix() for png in generated_dir.rglob('*.png')}


def check(generated, referenced):
    """Returns (generated but not referenced, referenced but not generated in the automated folders)."""
    unused = sorted(generated - referenced)
    automated_folders = {image.rsplit('/', 1)[0] for image in generated}
    open_images = sorted(image for image in referenced - generated if image.rsplit('/', 1)[0] in automated_folders)
    return unused, open_images


def report(unused, open_images):
    if unused:
        print('Generated, but not used by the documentation (renamed there? wrong name in TutorialLanguage?):')
        for image in unused:
            print(f'  {image}')
    if open_images:
        print('Used by the documentation, but not generated (taken by hand, or not yet automated):')
        by_folder = defaultdict(list)
        for image in open_images:
            folder, name = image.rsplit('/', 1)
            by_folder[folder].append(name)
        for folder, names in by_folder.items():
            print(f'  {folder}: {len(names)}')
            for name in names:
                print(f'    {name}')


def self_test():
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        content = tmp / 'content'
        (content / 'a').mkdir(parents=True)
        (content / 'a' / 'page.adoc').write_text(
            ':images-folder: {images}part-one/\n'
            'image::{images-folder}101one.png[align="center"]\n'
            'text image:{images-folder}Icon.png[] more\n'
            'image::{images-folder}102two.png[]\n', encoding='utf-8')
        (content / 'a' / 'other.adoc').write_text('no images folder\nimage::{images-folder}x.png[]\n',
                                                  encoding='utf-8')
        used = referenced_images(content)
        assert used == {'part-one/101one', 'part-one/Icon', 'part-one/102two'}, used
        unused, open_images = check({'part-one/101one', 'part-one/103renamed'}, used)
        assert unused == ['part-one/103renamed'], unused
        assert open_images == ['part-one/102two', 'part-one/Icon'], open_images
        # a folder without generated images is not automated yet, so its images are not open
        assert check({'part-one/101one'}, used | {'part-two/201x'})[1] == ['part-one/102two', 'part-one/Icon']
    print('self test OK')


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--self-test', action='store_true', help='run the built-in test and exit')
    parser.add_argument('--generated', help='directory with the generated screenshots')
    parser.add_argument('--doc-repo', help='root of the checked out documentation repository')
    parser.add_argument('--content-subpath', default='src/main/jbake/content',
                        help='folder with the pages in the documentation repository')
    parser.add_argument('--fail-on-missing', action='store_true',
                        help='exit code 1 also if images of automated parts are not generated')
    args = parser.parse_args()

    if args.self_test:
        self_test()
        return
    for required in ('generated', 'doc_repo'):
        if getattr(args, required) is None:
            parser.error(f"--{required.replace('_', '-')} is required")
    generated_dir = Path(args.generated)
    content_dir = Path(args.doc_repo) / args.content_subpath
    for directory in (generated_dir, content_dir):
        if not directory.is_dir():
            print(f'Error: {directory} does not exist', file=sys.stderr)
            sys.exit(2)

    unused, open_images = check(generated_images(generated_dir), referenced_images(content_dir))
    report(unused, open_images)
    if unused or (open_images and args.fail_on_missing):
        sys.exit(1)


if __name__ == '__main__':
    main()
