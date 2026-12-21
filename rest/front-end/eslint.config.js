import neostandard from 'neostandard'
import reactHooks from 'eslint-plugin-react-hooks'

// Standard style on ESLint 10 flat config, replacing the `standard` CLI that
// is pinned to the end-of-life ESLint 8 (see issue #408). React logic rules
// beyond the hooks ones will return when eslint-plugin-react supports
// ESLint 10 (jsx-eslint/eslint-plugin-react#3977).
export default [
  {
    name: 'app/ignores',
    ignores: ['build/']
  },
  ...neostandard(),
  {
    ...reactHooks.configs.flat.recommended,
    name: 'app/react-hooks'
  }
]
