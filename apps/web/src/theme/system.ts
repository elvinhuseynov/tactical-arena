import { createSystem, defaultConfig, defineConfig } from '@chakra-ui/react';

/**
 * Restrained, Apple-inspired system: platform font, one accent, neutral surfaces that adapt to dark mode,
 * size-specific tracking (tight on display text, neutral on body).
 */
const config = defineConfig({
  // Dark styles follow the OS setting through CSS alone. Chakra's default `dark` condition relies on a `.dark`
  // class set by a client script, which React 19 rejects during hydration. `light` must move too: Chakra's own
  // tokens put light values under `:root, .light`, which would outrank the dark media rule.
  conditions: {
    light: '@media (prefers-color-scheme: light)',
    dark: '@media (prefers-color-scheme: dark)',
  },
  globalCss: {
    body: {
      bg: 'surface.canvas',
      color: 'ink.primary',
      fontFeatureSettings: '"kern"',
    },
  },
  theme: {
    tokens: {
      fonts: {
        heading: {
          value: '-apple-system, BlinkMacSystemFont, "SF Pro Display", system-ui, "Segoe UI", Roboto, sans-serif',
        },
        body: { value: '-apple-system, BlinkMacSystemFont, "SF Pro Text", system-ui, "Segoe UI", Roboto, sans-serif' },
        mono: { value: 'ui-monospace, "SF Mono", Menlo, monospace' },
      },
      radii: { card: { value: '18px' } },
    },
    semanticTokens: {
      colors: {
        surface: {
          canvas: { value: { base: '#f5f5f7', _dark: '#000000' } },
          card: { value: { base: '#ffffff', _dark: '#1c1c1e' } },
          material: { value: { base: 'rgba(245,245,247,0.72)', _dark: 'rgba(22,22,23,0.72)' } },
          /** Chrome over busy content (the sticky action bar): text underneath must not compete with its controls. */
          bar: { value: { base: 'rgba(245,245,247,0.94)', _dark: 'rgba(22,22,23,0.94)' } },
        },
        ink: {
          primary: { value: { base: '#1d1d1f', _dark: '#f5f5f7' } },
          secondary: { value: { base: '#6e6e73', _dark: '#98989d' } },
        },
        hairline: { value: { base: 'rgba(0,0,0,0.08)', _dark: 'rgba(255,255,255,0.12)' } },
        accent: { value: { base: '#0071e3', _dark: '#0a84ff' } },
        team: {
          blue: { value: { base: '#0071e3', _dark: '#0a84ff' } },
          red: { value: { base: '#e5352b', _dark: '#ff453a' } },
        },
        pitch: {
          grass: { value: { base: '#3f7d4a', _dark: '#2b5a34' } },
          line: { value: { base: 'rgba(255,255,255,0.85)', _dark: 'rgba(255,255,255,0.7)' } },
        },
      },
    },
    textStyles: {
      display: {
        value: { fontFamily: 'heading', fontWeight: '700', fontSize: { base: '2.25rem', md: '3.5rem' }, lineHeight: '1.05', letterSpacing: '-0.025em' },
      },
      title: { value: { fontFamily: 'heading', fontWeight: '600', fontSize: '1.375rem', lineHeight: '1.2', letterSpacing: '-0.015em' } },
      body: { value: { fontSize: '1.0625rem', lineHeight: '1.5', letterSpacing: '-0.005em' } },
      caption: { value: { fontSize: '0.8125rem', lineHeight: '1.4', letterSpacing: '0.005em' } },
    },
  },
});

export const system = createSystem(defaultConfig, config);
