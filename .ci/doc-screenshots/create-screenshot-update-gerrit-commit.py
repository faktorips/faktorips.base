#!/usr/bin/env python3
"""
Copies changed screenshots and the sample solutions into the documentation repository and uploads them as a
Gerrit change. Reads the list of changed files written by screenshot_diff.py (relative paths below --generated).
The sample solutions (--samples, written by the screenshot tests, see SampleSolutions) are copied completely: what
the tests write replaces the same kind of files in the sample solution folders, so renamed or removed files
disappear; the files that the tests do not write (license files, .gitignore, ...) stay. sample-sync.json of the
documentation repository lists files that the sync keeps although it replaces their folder (TutorialTest.java: the
code of later chapters) and the AsciiDoc tags that the tutorial text uses to include code from the sample solutions.

Usage:
    python3 .ci/doc-screenshots/create-screenshot-update-gerrit-commit.py \\
        --generated target/doc-screenshots/tutorial \\
        --doc-repo ../faktorips.tutorial.asciidoc \\
        --images-subpath src/main/jbake/assets/images/content \\
        --changed-list target/screenshot-diffs/changed-screenshots.txt \\
        --samples target/doc-screenshots/samples \\
        --gerrit-remote ssh://jenkins-f10org@gerrit.faktorzehn.de:29418/faktorips/faktorips.tutorial.asciidoc \\
        --branch main --ci
"""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
import uuid
from pathlib import Path

DEFAULT_COMMIT_MESSAGE = "FIPS-15846 :: Update tutorial screenshots and sample solutions"


def is_part_of_sample(path):
    """Whether the file (relative to the project folder of a sample solution, with slashes) is written by the tests:
    all of the project except what the IDE derives and the license files (see SampleSolutions)."""
    if path.startswith('.settings/'):
        return path.endswith('.prefs')
    return path not in ('.project', '.classpath', '.gitignore', 'LICENSE.txt', 'agpl-3.0.txt')


def sample_projects(samples_dir):
    """The project folders below --samples: <sample folder>/<project>, two levels deep."""
    return sorted(project for folder in samples_dir.iterdir() if folder.is_dir()
                  for project in folder.iterdir() if project.is_dir())


def load_sync_config(doc_repo):
    """sample-sync.json of the documentation repository: files that the tests do not create and that the sync keeps
    ("keep"), and the AsciiDoc tags of the code that the tutorial text includes ("tags": file -> tag -> the lines of the
    tagged code). The tags are not part of what a reader creates, so they are added to the copied files."""
    config_file = doc_repo / 'sample-sync.json'
    if not config_file.is_file():
        return {'keep': [], 'tags': {}}
    return json.loads(config_file.read_text(encoding='utf-8'))


def tag_comment(file, kind, tag, indent):
    if file.suffix == '.xml':
        return f'{indent}<!-- {kind}::{tag}[] -->'
    return f'{indent}// {kind}::{tag}[]'


def find_region(lines, region):
    """The first and last (exclusive) line of the code in the lines, ignoring white space, so a line break that the
    formatter of the generator sets differently does not matter. None if the code is not there."""
    target = ''.join(''.join(line.split()) for line in region)
    for first in range(len(lines)):
        accumulated = ''
        for last in range(first, len(lines)):
            accumulated += ''.join(lines[last].split())
            if accumulated == target:
                return first, last + 1
            if not target.startswith(accumulated):
                break
    return None


def add_tags(file, tags):
    """Inserts the tag comments around the lines of every tag; fails if the code is not in the file (the tutorial
    text and the generated code differ then, which has to be looked at)."""
    lines = file.read_text(encoding='utf-8').split('\n')
    for tag, region in tags.items():
        found = find_region(lines, region)
        if found is None:
            print(f"ERROR: the code of the tag '{tag}' of the tutorial text is not in {file}:\n  "
                  + "\n  ".join(region), file=sys.stderr)
            sys.exit(2)
        first, last = found
        indent = lines[first][:len(lines[first]) - len(lines[first].lstrip())]
        lines[last:last] = [tag_comment(file, 'end', tag, indent)]
        lines[first:first] = [tag_comment(file, 'tag', tag, indent)]
    file.write_text('\n'.join(lines), encoding='utf-8', newline='')


def update_product_dates(samples_dir, kept_files):
    """The files that the sync keeps (TutorialTest.java) refer to product components by name with the date suffix that
    the wizard adds. The new suffix of a product that exists once in the generated sample solution replaces the old one."""
    months = {}
    for product in samples_dir.rglob('*.ipsproduct'):
        match = re.fullmatch(r'(.+) (\d{4}-\d{2})', product.stem)
        if match:
            months.setdefault(match.group(1), set()).add(match.group(2))
    for file in kept_files:
        if not file.is_file():
            continue
        text = file.read_text(encoding='utf-8')
        for name, found in months.items():
            if len(found) == 1:
                text = re.sub(re.escape(name) + r' \d{4}-\d{2}', f'{name} {next(iter(found))}', text)
        file.write_text(text, encoding='utf-8', newline='')


SAMPLE_FOLDERS = ('Musterlösung', 'MusterlösungModellPartitionierung', 'MusterlösungSeparatesDeployment',
                  'SampleSolution', 'SampleSolutionModelPartitioning', 'SampleSolutionSeparateDeployment')


def sync_faktorips_version(doc_repo):
    """Sets the property faktorips.version of all projects of the sample solutions (also those that the tests do not
    create, the separate deployment) to the Faktor-IPS version of the tutorial text (property faktorips-version of its
    pom.xml). The tests run with the version of the build, which differs from it as long as the tutorial uses a
    published version. The version of the projects themselves comes from the archetype (-Dversion), the projects depend
    on each other with ${project.version}."""
    match = re.search(r'<faktorips-version>([^<]+)</faktorips-version>',
                      (doc_repo / 'pom.xml').read_text(encoding='utf-8'))
    if not match:
        print("ERROR: faktorips-version not found in the pom.xml of the tutorial", file=sys.stderr)
        sys.exit(2)
    for folder in SAMPLE_FOLDERS:
        for pom in sorted((doc_repo / folder).glob('*/pom.xml')):
            text, count = re.subn(r'(<faktorips\.version>)[^<]+(</faktorips\.version>)',
                                  lambda m: m.group(1) + match.group(1) + m.group(2),
                                  pom.read_text(encoding='utf-8'))
            if count != 1:
                print(f"ERROR: faktorips.version not found in {pom}", file=sys.stderr)
                sys.exit(2)
            pom.write_text(text, encoding='utf-8', newline='')


def copy_samples(samples_dir, doc_repo):
    """Replaces the files of the sample solutions that the tests write; returns the changed top-level folders."""
    config = load_sync_config(doc_repo)
    keep = {Path(f).as_posix() for f in config['keep']}
    folders = set()
    for project in sample_projects(samples_dir):
        target = doc_repo / project.relative_to(samples_dir)
        if target.is_dir():
            for existing in sorted(target.rglob('*'), reverse=True):
                relative = existing.relative_to(target).as_posix()
                if existing.is_file() and is_part_of_sample(relative) and existing.relative_to(doc_repo).as_posix() not in keep:
                    existing.unlink()
                elif existing.is_dir() and not any(existing.iterdir()):
                    existing.rmdir()
        for file in sorted(f for f in project.rglob('*') if f.is_file()):
            destination = target / file.relative_to(project)
            if destination.relative_to(doc_repo).as_posix() in keep:
                continue
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(file, destination)
            tags = config['tags'].get(destination.relative_to(doc_repo).as_posix())
            if tags:
                add_tags(destination, tags)
        folders.add(project.relative_to(samples_dir).parts[0])
    sync_faktorips_version(doc_repo)
    update_product_dates(samples_dir, [doc_repo / f for f in keep])
    return sorted(folders)


def run(cmd, cwd, check=True):
    print(f"  $ {' '.join(str(c) for c in cmd)}")
    result = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)
    if result.stdout:
        print(result.stdout)
    if result.stderr:
        print(result.stderr, file=sys.stderr)
    if check and result.returncode != 0:
        sys.exit(result.returncode)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--generated', required=True, help='directory with the generated screenshots')
    parser.add_argument('--doc-repo', required=True, help='root of the checked out documentation repository')
    parser.add_argument('--images-subpath', required=True,
                        help='folder with the images in the documentation repository')
    parser.add_argument('--changed-list', required=True,
                        help='text file with the changed files, relative to --generated, one per line')
    parser.add_argument('--samples', default=None,
                        help='directory with the generated sample solutions (<sample folder>/<project>), optional')
    parser.add_argument('--gerrit-remote', required=True, help='Gerrit URL to push to (with --ci)')
    parser.add_argument('--branch', default='main', help='target branch of the change (default: main)')
    parser.add_argument('--commit-message', default=DEFAULT_COMMIT_MESSAGE,
                        help=f'one-line commit message (default: "{DEFAULT_COMMIT_MESSAGE}")')
    parser.add_argument('--git-user-name', default=None, help='git user.name (default: existing git configuration)')
    parser.add_argument('--git-user-email', default=None, help='git user.email (default: existing git configuration)')
    parser.add_argument('--ci', action='store_true', help='CI mode: git push instead of git-review')
    args = parser.parse_args()

    generated_dir = Path(args.generated)
    doc_repo = Path(args.doc_repo).resolve()
    doc_images_dir = doc_repo / args.images_subpath
    changed_list = Path(args.changed_list)

    changed = []
    if changed_list.exists():
        changed = [line.strip() for line in changed_list.read_text().splitlines() if line.strip()]
    samples_dir = Path(args.samples) if args.samples else None
    if not changed and not (samples_dir and samples_dir.is_dir()):
        print("No changes - nothing to do")
        sys.exit(0)

    print(f"\nCopying {len(changed)} images:\n  " + "\n  ".join(changed))
    for name in changed:
        src = generated_dir / name
        dst = doc_images_dir / name
        if not src.exists():
            print(f"ERROR: {src} not found", file=sys.stderr)
            sys.exit(1)
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)

    sample_folders = []
    if samples_dir and samples_dir.is_dir():
        sample_folders = copy_samples(samples_dir, doc_repo)
        print("\nCopied the sample solutions:\n  " + "\n  ".join(sample_folders))

    run(['git', 'add', str(doc_images_dir.relative_to(doc_repo))] + sample_folders, cwd=doc_repo)
    status = run(['git', 'status', '--porcelain'], cwd=doc_repo, check=False)
    if not status.stdout.strip():
        print("git does not recognize any changes")
        sys.exit(0)

    if args.git_user_name:
        run(['git', 'config', 'user.name', args.git_user_name], cwd=doc_repo)
    if args.git_user_email:
        run(['git', 'config', 'user.email', args.git_user_email], cwd=doc_repo)

    change_id = "I" + hashlib.sha1(str(uuid.uuid4()).encode()).hexdigest()
    run(['git', 'commit', '-m', f"{args.commit_message}\n\nChange-Id: {change_id}\n"], cwd=doc_repo)

    if args.ci:
        result = run(['git', 'push', args.gerrit_remote, f'HEAD:refs/for/{args.branch}'], cwd=doc_repo, check=False)
    else:
        result = run(['git', 'review', args.branch], cwd=doc_repo, check=False)
    if result.returncode != 0:
        print("\nERROR: upload to Gerrit failed.", file=sys.stderr)
        sys.exit(result.returncode)

    change_url = None
    for line in (result.stdout + result.stderr).splitlines():
        stripped = line.strip()
        if stripped.startswith('remote:'):
            stripped = stripped[len('remote:'):].strip()
        if stripped.startswith(('https://gerrit', 'http://gerrit')):
            change_url = stripped.split()[0]
            break
    if change_url:
        Path('gerrit-change-url.txt').write_text(change_url + '\n')
        print(f"\nGerrit change: {change_url}")
    else:
        print("\nUploaded to Gerrit (URL not found in the output).")
    print("Please review the change in Gerrit and submit or abandon it.")


if __name__ == '__main__':
    main()
