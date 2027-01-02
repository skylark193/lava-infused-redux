// commitlint config for the Lint Commits CI job (wagoid/commitlint-github-action,
// which loads ./commitlint.config.mjs by default — a .js config here would be
// treated as CommonJS by the action image and crash).
// Standard Conventional Commits (build/chore/ci/docs/feat/fix/perf/refactor/test), with
// two rules relaxed for Dependabot, whose `chore(deps)` commits capitalise the subject
// ("Bump X from Y to Z") and carry long "updated dependencies" body lines — without
// these, every dependency PR fails the required check and can never auto-merge.
export default {
  extends: ['@commitlint/config-conventional'],
  rules: {
    // Dependabot subjects start capital; our own commits stay lowercase by habit.
    'subject-case': [0],
    // Dependency lists in Dependabot bodies are single long lines.
    'body-max-line-length': [0],
  },
};
