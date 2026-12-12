import postcssCascadeLayers from '@csstools/postcss-cascade-layers';
import tailwindcss from '@tailwindcss/vite';
import legacy from '@vitejs/plugin-legacy';
import react from '@vitejs/plugin-react';
import fs from 'fs';
import path from 'path';
import postcss from 'postcss';
import postcssPresetEnv from 'postcss-preset-env';
import {defineConfig, type Plugin} from 'vite';

function androidCompatCss(): Plugin {
  const processor = postcss([
    postcssCascadeLayers(),
    postcssPresetEnv({
      browsers: ['android >= 10', 'chrome >= 74'],
      stage: 2,
      features: {
        'cascade-layers': false,
        'custom-properties': false,
        'is-pseudo-class': true,
        'logical-properties-and-values': true,
      },
    }),
  ]);

  return {
    name: 'android-compat-css',
    apply: 'build',
    enforce: 'post',
    async generateBundle(_options, bundle) {
      for (const chunk of Object.values(bundle)) {
        if (chunk.type === 'asset' && chunk.fileName.endsWith('.css')) {
          const rawCss =
            typeof chunk.source === 'string'
              ? chunk.source
              : Buffer.from(chunk.source).toString('utf8');
          const result = await processor.process(rawCss.replace(/:where\(/g, ':is('), {
            from: chunk.fileName,
            to: chunk.fileName,
          });
          chunk.source = result.css;
        }
      }
    },
  };
}

export default defineConfig(() => {
  const rootDir = import.meta.dirname;
  return {
    // Relative asset URLs so the bundle works from an Android asset directory.
    base: './',
    plugins: [
      react(),
      tailwindcss(),
      legacy({
        targets: ['android >= 10', 'chrome >= 74'],
        modernPolyfills: true,
        renderLegacyChunks: true,
      }),
      androidCompatCss(),
      // Copies src/assets into dist/ so root-relative URLs like
      // "/src/assets/images/..." (e.g. generate_image output) still resolve
      // in production builds. Do not remove.
      {
        name: 'copy-unbundled-src-assets',
        apply: 'build',
        closeBundle(error?: Error): void {
          if (error) {
            return;
          }
          const distDir = path.resolve(rootDir, 'dist');
          const srcAssets = path.resolve(rootDir, 'src/assets');
          const distAssets = path.resolve(distDir, 'src/assets');
          if (fs.existsSync(distDir) && fs.existsSync(srcAssets)) {
            fs.cpSync(srcAssets, distAssets, {recursive: true, force: true});
          }
        },
      },
    ],
    build: {
      chunkSizeWarningLimit: 800,
    },
    resolve: {
      alias: {
        '@': path.resolve(rootDir, '.'),
      },
    },
    server: {
      // HMR is disabled in AI Studio via DISABLE_HMR env var.
      // Do not modify—file watching is disabled to prevent flickering during agent edits.
      hmr: process.env.DISABLE_HMR !== 'true',
      // Disable file watching when DISABLE_HMR is true to save CPU during agent edits.
      watch: process.env.DISABLE_HMR === 'true' ? null : {},
    },
  };
});
