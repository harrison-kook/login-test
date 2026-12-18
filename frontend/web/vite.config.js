import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // /api 프록시 대상: 백엔드를 다른 포트로 띄우면 BACKEND_URL=http://localhost:<포트> 로 개발 서버를 띄운다.
  server: { proxy: { '/api': process.env.BACKEND_URL || 'http://localhost:8080' } },
  test: { environment: 'jsdom' },
});
