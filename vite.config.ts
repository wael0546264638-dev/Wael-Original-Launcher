import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import fs from 'fs';
import path from 'path';
import {fileURLToPath} from 'url';
import {defineConfig} from 'vite';

const ROOT_DIR = path.dirname(fileURLToPath(import.meta.url));

export default defineConfig(() => {
  return {
    base: './',
    plugins: [
      react(),
      tailwindcss(),
      // Copies src/assets/images into dist/ and syncs dist/ into shared/assets/www/
      // without duplicating fonts (fonts live once in shared/assets/fonts/).
      {
        name: 'copy-unbundled-src-assets',
        apply: 'build',
        closeBundle(error?: Error): void {
          if (error) {
            return;
          }
          const distDir = path.resolve(ROOT_DIR, 'dist');
          const srcImages = path.resolve(ROOT_DIR, 'src/assets/images');
          const distImages = path.resolve(distDir, 'src/assets/images');
          if (fs.existsSync(distDir) && fs.existsSync(srcImages)) {
            fs.cpSync(srcImages, distImages, {recursive: true, force: true});
          }
          const wwwDir = path.resolve(ROOT_DIR, 'shared/assets/www');
          if (fs.existsSync(distDir)) {
            const wwwAssets = path.resolve(wwwDir, 'assets');
            if (fs.existsSync(wwwAssets)) {
              fs.rmSync(wwwAssets, {recursive: true, force: true});
            }
            const wwwDupFonts = path.resolve(wwwDir, 'src/assets/fonts');
            if (fs.existsSync(wwwDupFonts)) {
              fs.rmSync(wwwDupFonts, {recursive: true, force: true});
            }
            fs.mkdirSync(wwwDir, {recursive: true});
            fs.cpSync(distDir, wwwDir, {recursive: true, force: true});
            const wwwDupAssetsFonts = path.resolve(wwwDir, 'assets/fonts');
            if (fs.existsSync(wwwDupAssetsFonts)) {
              fs.rmSync(wwwDupAssetsFonts, {recursive: true, force: true});
            }
          }
        },
      },
    ],
    build: {
      rollupOptions: {
        output: {
          manualChunks(id: string) {
            if (id.includes('/src/data.js') || id.includes('/src/locationsData.js')) {
              return 'data-catalog';
            }
            if (id.includes('/src/liveApi.js')) {
              return 'live-api';
            }
          },
        },
      },
    },
    resolve: {
      alias: {
        '@': path.resolve(ROOT_DIR, '.'),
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
