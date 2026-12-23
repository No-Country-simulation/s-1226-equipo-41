// @ts-check
import eslint from '@eslint/js';
import angular from 'angular-eslint';
import { defineConfig, globalIgnores } from 'eslint/config';
import { createTypeScriptImportResolver } from 'eslint-import-resolver-typescript';
import importX from 'eslint-plugin-import-x';
import eslintPluginPrettierRecommended from 'eslint-plugin-prettier/recommended';
import simpleImportSort from 'eslint-plugin-simple-import-sort';
import tseslint from 'typescript-eslint';

// Each new folder under features/ must be added here so it stays isolated from the others.
const features = ['account', 'meetings', 'lobby', 'room'];

const boundaryZones = [
	{
		target: './src/app/shared',
		from: ['./src/app/core', './src/app/features'],
		message: 'shared/ cannot depend on core/ or features/.'
	},
	{
		target: './src/app/core',
		from: './src/app/features',
		message: 'core/ cannot depend on features/.'
	},
	...features.map(feature => ({
		target: `./src/app/features/${feature}`,
		from: './src/app/features',
		except: [`./${feature}`],
		message: 'A feature cannot import from another feature: move the shared code to shared/ or core/.'
	}))
];

export default defineConfig([
	globalIgnores(['dist', '.angular']),
	{
		files: ['**/*.ts'],
		extends: [
			eslint.configs.recommended,
			tseslint.configs.recommended,
			tseslint.configs.stylistic,
			angular.configs.tsRecommended,
			eslintPluginPrettierRecommended
		],
		processor: angular.processInlineTemplates,
		plugins: {
			'import-x': importX,
			'simple-import-sort': simpleImportSort
		},
		settings: {
			'import-x/resolver-next': [createTypeScriptImportResolver({ project: './tsconfig.app.json' })]
		},
		rules: {
			'@angular-eslint/directive-selector': ['error', { type: 'attribute', prefix: 'mf', style: 'camelCase' }],
			'@angular-eslint/component-selector': ['error', { type: 'element', prefix: 'mf', style: 'kebab-case' }],
			'@typescript-eslint/no-explicit-any': 'error',
			'@typescript-eslint/no-unused-vars': [
				'warn',
				{
					argsIgnorePattern: '^_',
					varsIgnorePattern: '^_',
					caughtErrorsIgnorePattern: '^_'
				}
			],
			'@typescript-eslint/consistent-type-imports': ['error', { fixStyle: 'inline-type-imports' }],
			'no-console': ['warn', { allow: ['warn', 'error'] }],
			'simple-import-sort/imports': 'error',
			'simple-import-sort/exports': 'error',
			'import-x/no-restricted-paths': ['error', { basePath: '.', zones: boundaryZones }]
		}
	},
	{
		files: ['**/*.html'],
		extends: [
			angular.configs.templateRecommended,
			angular.configs.templateAccessibility,
			eslintPluginPrettierRecommended
		],
		rules: {
			'prettier/prettier': ['error', { parser: 'angular' }]
		}
	}
]);
