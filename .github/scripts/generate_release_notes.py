import json
import os
import re
import subprocess
import urllib.parse
import urllib.request


repository = os.environ["GITHUB_REPOSITORY"]
server_url = os.environ.get("GITHUB_SERVER_URL", "https://github.com")
api_url = os.environ.get("GITHUB_API_URL", "https://api.github.com")
repo_url = f"{server_url}/{repository}"
release_tag = os.environ["RELEASE_TAG"]
token = os.environ["GH_TOKEN"]


def git(*args):
    return subprocess.check_output(["git", *args], text=True).strip()


def request_api(path, payload=None):
    request = urllib.request.Request(
        f"{api_url}/repos/{repository}/{path}",
        data=json.dumps(payload).encode() if payload is not None else None,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "X-GitHub-Api-Version": "2022-11-28",
        },
    )
    with urllib.request.urlopen(request) as response:
        return json.load(response)


def previous_tag():
    try:
        return git("describe", "--tags", "--abbrev=0", "HEAD^")
    except subprocess.CalledProcessError:
        return ""


def clean_title(text):
    if ":" in text:
        text = text.split(":", 1)[1].strip()
    return text[0].upper() + text[1:] if text else text


def github_authors(shas, base_tag):
    authors = {}
    if not shas:
        return authors
    if base_tag:
        base = urllib.parse.quote(base_tag, safe="")
        path = f"compare/{base}...{git('rev-parse', 'HEAD')}"
    else:
        path = "commits"
    page = 1
    while True:
        result = request_api(f"{path}?per_page=100&page={page}")
        commits = result["commits"] if base_tag else result
        for commit in commits:
            author = commit.get("author")
            if commit["sha"] in shas and author and author.get("type") == "User":
                authors[commit["sha"]] = author["login"]
        if len(commits) < 100:
            break
        page += 1
    return authors


def new_contributors(base_tag):
    payload = {"tag_name": release_tag, "target_commitish": git("rev-parse", "HEAD")}
    if base_tag:
        payload["previous_tag_name"] = base_tag
    notes = request_api("releases/generate-notes", payload)["body"]
    match = re.search(r"(?m)^## New Contributors\s*\n(.*?)(?=^## |^\*\*Full Changelog\*\*|\Z)", notes, re.DOTALL)
    return match.group(1).strip() if match else ""


def main():
    base_tag = previous_tag()
    log_range = f"{base_tag}..HEAD" if base_tag else "HEAD"
    lines = git("log", log_range, "--format=%H%x09%s").splitlines()
    commits = [line.split("\t", 1) for line in lines if "\t" in line]
    authors = github_authors({sha for sha, _ in commits}, base_tag)
    first_contributors = new_contributors(base_tag)

    features, fixes, all_commits = [], [], []
    for sha, subject in commits:
        link = f"[{sha[:7]}]({repo_url}/commit/{sha})"
        author = f" by @{authors[sha]}" if sha in authors else ""
        all_commits.append(f"- {subject}{author} ({link})")
        lower = subject.lower()
        if lower.startswith("feat"):
            features.append(f"- {clean_title(subject)}")
        elif lower.startswith("fix") or lower.startswith("perf"):
            fixes.append(f"- {clean_title(subject)}")

    user_notes = []
    if features:
        user_notes.append("### What's New\n" + "\n".join(features))
    if fixes:
        user_notes.append("### Fixes\n" + "\n".join(fixes))
    if not user_notes:
        user_notes.append("### What's New\n- Performance improvements and bug fixes")

    body = ["\n\n".join(user_notes), "---"]
    if first_contributors:
        body.append("## New Contributors\n\n" + first_contributors)
    details = [
        "### Detailed Changelog",
        "<details>",
        "<summary>Click to view all commits</summary>\n",
        "\n".join(all_commits) if all_commits else "- No commit history",
        "\n</details>",
    ]
    if base_tag:
        details.append(f"\n**Full Changelog**: {repo_url}/compare/{base_tag}...{release_tag}")
    body.append("\n".join(details))
    with open("release-notes.md", "w", encoding="utf-8") as output:
        output.write("\n\n".join(body) + "\n")


if __name__ == "__main__":
    main()
