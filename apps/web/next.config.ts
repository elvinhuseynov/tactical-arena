import type { NextConfig } from 'next';

const API_BASE_URL = process.env.API_BASE_URL ?? 'http://localhost:8080';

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
