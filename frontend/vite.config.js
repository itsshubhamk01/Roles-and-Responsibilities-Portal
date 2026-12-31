import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
export default defineConfig({plugins:[react()],build:{rollupOptions:{output:{manualChunks:{charts:["recharts"],http:["axios"]}}}},server:{port:5173,proxy:{'/api':'http://localhost:8080','/actuator':'http://localhost:8080'}}});
