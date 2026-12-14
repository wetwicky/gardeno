// US-APP-32, ADR 0012: every commit of a pull request follows Conventional Commits (checked by commit-lint.yml).
// Merge commits are ignored by commitlint's default ignores, so defaultIgnores must stay on.
export default {
  extends: ['@commitlint/config-conventional'],
  helpUrl: 'https://www.conventionalcommits.org/en/v1.0.0/',
  rules: {
    'body-max-line-length': [0],
    'footer-max-line-length': [0],
    'subject-case': [0],
  },
};
