import globals from 'globals';import react from 'eslint-plugin-react';
export default [{files:['src/**/*.{js,jsx}'],languageOptions:{ecmaVersion:'latest',sourceType:'module',globals:globals.browser,parserOptions:{ecmaFeatures:{jsx:true}}},plugins:{react},rules:{'no-undef':'error','no-unreachable':'error','react/jsx-no-undef':'error'}}];
