# Publishing to `miziao/1.20Create_BREAK`

Use a clean clone of the target repository so the existing Git history stays
intact. The current workspace is the source tree to mirror into that clone.

## Prerequisites

- Git installed
- GitHub account with write access to `miziao/1.20Create_BREAK`
- Optional: GitHub CLI (`gh`) if you want to create the pull request from the
  command line

## Publish as a pull request

```powershell
cd D:\
git clone https://github.com/miziao/1.20Create_BREAK.git 1.20Create_BREAK-publish
cd 1.20Create_BREAK-publish
git switch master
git pull --ff-only
git switch -c neoforge-1.21.1

robocopy "D:\1.21.1neoforge create_break" "." /MIR /XD .git .gradle build run .idea .vscode /XF "*.log"
.\gradlew.bat build

git status
git add -A
git commit -m "Port Create Break to NeoForge 1.21.1"
git push -u origin neoforge-1.21.1
```

Then open a pull request from `neoforge-1.21.1` into `master`.

If `gh` is installed and authenticated, you can create the PR with:

```powershell
gh pr create --base master --head neoforge-1.21.1 --title "Port Create Break to NeoForge 1.21.1" --body "Ports Create Break to Minecraft 1.21.1 NeoForge and adds CI/release workflows."
```

## Publish directly to `master`

Only do this if you intentionally want to replace the current `master` contents
with this 1.21.1 NeoForge port.

```powershell
git switch master
git merge --ff-only neoforge-1.21.1
git push origin master
```

## Create a GitHub Release

After the 1.21.1 NeoForge port is merged to `master`, create and push a version
tag. The release workflow will build the jar and upload it to the GitHub
Release.

```powershell
git switch master
git pull --ff-only
git tag v1.0.0-neoforge-1.21.1
git push origin v1.0.0-neoforge-1.21.1
```
