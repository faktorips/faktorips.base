#!/usr/bin/env python3
"""
Copies changed screenshots into the documentation repository and uploads them as a Gerrit change.
Reads the list of changed files written by screenshot_diff.py (relative paths below --generated).

Usage:
    python3 .ci/doc-screenshots/create-screenshot-update-gerrit-commit.py \\
        --generated target/doc-screenshots/tutorial \\
        --doc-repo ../faktorips.tutorial.asciidoc \\
        --images-subpath src/main/jbake/assets/images/content \\
        --changed-list target/screenshot-diffs/changed-screenshots.txt \\
        --gerrit-remote ssh://jenkins-f10org@gerrit.faktorzehn.de:29418/faktorips/faktorips.tutorial.asciidoc \\
        --branch main --ci
"""
import argparse
import hashlib
import shutil
import subprocess
import sys
import uuid
from pathlib import Path

DEFAULT_COMMIT_MESSAGE = "FIPS-15846 :: Update tutorial screenshots"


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

    if not changed_list.exists():
        print("No changed-screenshots.txt - nothing to do")
        sys.exit(0)
    changed = [line.strip() for line in changed_list.read_text().splitlines() if line.strip()]
    if not changed:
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

    run(['git', 'add', str(doc_images_dir.relative_to(doc_repo))], cwd=doc_repo)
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
