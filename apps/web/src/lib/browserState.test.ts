import { describe, expect, it } from 'vitest';
import { isPrivateHost } from '@/lib/browserState';

describe('LAN game or hosted site', () => {
  it('treats localhost, .local names and private IPv4 ranges as a LAN game', () => {
    for (const host of ['localhost', 'app.localhost', 'macbook.local', '127.0.0.1', '[::1]', '10.45.0.248', '192.168.2.1', '172.16.0.4', '172.31.255.1']) {
      expect(isPrivateHost(host), host).toBe(true);
    }
  });

  it('treats public names and addresses as the hosted site', () => {
    for (const host of ['tactical-arena.vercel.app', 'example.com', '172.32.0.1', '8.8.8.8', '192.169.0.1', 'local.example.com']) {
      expect(isPrivateHost(host), host).toBe(false);
    }
  });
});
