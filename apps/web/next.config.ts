import type { NextConfig } from 'next';

/**
 * Where the Spring API lives; the browser never calls it directly, only this app's /api proxy below. Locally it
 * defaults to http://localhost:8080. On Vercel (which sets VERCEL=1 during builds) it must be set, because the proxy
 * target is fixed at build time and a silent localhost default would break every API call on the live site.
 */
function apiBaseUrl(): string {
  const configured = process.env.API_BASE_URL?.trim().replace(/\/+$/, '');
  if (!configured) {
    if (process.env.VERCEL) throw new Error('API_BASE_URL is not set: add it to the Vercel project (for example https://tactical-arena-api.onrender.com).');
    return 'http://localhost:8080';
  }
  if (!/^https?:\/\/[^/]+$/.test(configured)) throw new Error(`API_BASE_URL must be an origin such as https://api.example.com, not ${configured}`);
  return configured;
}

const API_BASE_URL = apiBaseUrl();

const nextConfig: NextConfig = {
  cacheComponents: true,
  partialPrefetching: true,
  transpilePackages: ['@tactical-arena/contracts'],
  // Two managers on the same Wi-Fi (D-091): the dev server only serves its dev resources to localhost unless other
  // origins are listed. These are the private-network address ranges and .local host names; nothing public.
  allowedDevOrigins: ['192.168.*.*', '10.*.*.*', '172.*.*.*', '*.local'],
  // Browser calls to /api/* are proxied to the Spring backend, which owns all match state.
  async rewrites() {
    return [{ source: '/api/:path*', destination: `${API_BASE_URL}/api/:path*` }];
  },
};

export default nextConfig;
