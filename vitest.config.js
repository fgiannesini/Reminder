import {defineConfig} from 'vitest/config';

export default defineConfig({
    test: {
        environment: 'happy-dom',
        include: ['src/test/js/**/*.test.js'],
        coverage: {
            include: ['src/main/resources/static/js/**'],
            reporter: ['text'],
            // A negative threshold is the maximum number of uncovered entities
            thresholds: {lines: -1, branches: -1},
        },
    },
});
