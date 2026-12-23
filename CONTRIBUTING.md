# Contributing to the Data Privacy Toolkit

Thank you for considering a contribution. This document describes what a good
contribution looks like here; the [code of conduct](CODE_OF_CONDUCT.md) applies
to every interaction around it.

## The short version

1. Open or pick an [issue](https://github.com/IBM/data-privacy-toolkit/issues);
   the ones labeled `help wanted` or `good first issue` are looking for a pair
   of hands.
2. Fork the repository and create a branch for the change.
3. Make the change, with a test when there is something to test.
4. Commit it as a [conventional, signed-off commit](#commit-messages).
5. Open a pull request against `main`, and let the CI and a maintainer look at
   it. The pull request template asks for the motivation and for how the change
   was tested: both matter more than the size of the diff.

## Building and testing

[Building and testing](README.md#building-and-testing) in the README has the
commands. What matters before that: the modules are independent Gradle builds
that need **Java 21**, the library builds first because the other Java modules
read it from the local Maven repository, and the web UI needs **Node 22 or
later**.

A change is easier to review when its tests fail without it. The REST module
has controller-level tests for every feature endpoint, the library has one for
every masking and anonymization provider, and the web UI smoke suite drives the
real interface with a headless browser.

## Commit messages

The history follows [Conventional Commits](https://www.conventionalcommits.org):
a type, optionally a scope naming the module the change touches, then the change
in the imperative mood:

```
fix(library): say which value breaks IntervalGenerator
feat(rest): stop an exploration that exceeds its deadline, mid-run
chore(deps): update dependency vite to v8.4.5
```

The types in use are `feat`, `fix`, `test`, `docs`, `ci`, `build` and `chore`;
the scopes are module names like `library`, `rest`, `rest/front-end` or `spark`.
A pull request is merged as the commits it carries, so what you write is what
the history becomes.

## Sign your work

Every commit needs a `Signed-off-by` line, as the [Developer Certificate of
Origin](https://developercertificate.org/) requires: the statement that you
wrote the change and have the right to contribute it. The easiest way is to let
Git add it:

```
git commit -s
```

which appends `Signed-off-by: Your Name <you@example.com>` based on your Git
configuration. The [DCO app](https://github.com/apps/dco) checks every pull
request and points at the commits that miss it.

## What the CI does with a pull request

Every pull request builds every module on three JDK distributions, runs the
tests, lints and builds the web UI, and builds the REST container image, starts
it hardened and checks that it answers. The code is also analyzed by CodeQL,
and two checks deserve to be known before they surprise you:

**The vulnerability gate** scans the REST container image and fails on fixable
findings of high severity or above. The usual fix is to update the dependency
that carries them; when nobody can fix a finding yet, it can be accepted in
[`.grype.yaml`](.grype.yaml) with a comment saying why it is acceptable and when
the entry can go away.

**The coverage gate** measures the instruction coverage of every module and
fails when the overall figure drops below 60%; the report is in the summary of
the coverage run. Only the overall figure is enforced for now, because the
Spark module sits far below the others and a per-file threshold would fail
every change that touches it.

None of the checks needs credentials, so they run the same way on pull requests
from forks.

## Reporting a security vulnerability

Please do not open a public issue for one: use the *Report a vulnerability*
form of this repository on GitHub (Security tab), so that a fix can ship before
the details become public.
