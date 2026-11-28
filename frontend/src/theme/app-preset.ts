/**
 * SHELFMIND DESIGN TOKENS
 * Archival Indigo & Emerald Open-Access Reading System.
 * Light-first alabaster paper canvas with crisp midnight slate dark mode.
 */
import { definePreset } from '@primeuix/themes';
import Aura from '@primeuix/themes/aura';

const INDIGO = {
  50: '#eef2ff', 100: '#e0e7ff', 200: '#c7d2fe', 300: '#a5b4fc', 400: '#818cf8',
  500: '#6366f1', 600: '#4f46e5', 700: '#4338ca', 800: '#3730a3', 900: '#312e81', 950: '#1e1b4b'
};

const AI = {
  light: '#047857',
  lightSoft: 'rgba(5, 150, 105, 0.10)',
  dark: '#34d399',
  darkSoft: 'rgba(52, 211, 153, 0.14)'
};

const SURFACE = {
  0: '#ffffff',
  50: '#faf9f6',
  100: '#f3f1ec',
  200: '#e5e2da',
  300: '#d0ccc1',
  400: '#94a3b8',
  500: '#64748b',
  600: '#475569',
  700: '#334155',
  800: '#1e293b',
  900: '#111827',
  950: '#0b1120'
};

export const RADIUS = { xs: '4px', sm: '8px', md: '12px', lg: '16px', xl: '22px' };

export const FONT = {
  display: "'Newsreader Variable', Georgia, 'Times New Roman', serif",
  sans: "'Plus Jakarta Sans Variable', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif",
  mono: "'JetBrains Mono Variable', ui-monospace, SFMono-Regular, Menlo, monospace"
};

export const AppPreset = definePreset(Aura, {
  primitive: {
    borderRadius: { none: '0', xs: RADIUS.xs, sm: RADIUS.sm, md: RADIUS.sm, lg: RADIUS.md, xl: RADIUS.lg }
  },
  semantic: {
    primary: INDIGO,
    focusRing: { width: '2px', style: 'solid', offset: '2px', color: '{app.focus}' },
    colorScheme: {
      light: {
        surface: SURFACE,
        primary: { color: '{primary.700}', contrastColor: '#ffffff', hoverColor: '{primary.600}', activeColor: '{primary.800}' },
        highlight: { background: '{primary.50}', focusBackground: '{primary.100}', color: '{primary.900}', focusColor: '{primary.950}' },
        text: { color: '#0f172a', hoverColor: '#020617', mutedColor: '#475569', hoverMutedColor: '#334155' },
        content: { background: '#ffffff', hoverBackground: '{surface.100}', borderColor: '{surface.200}', color: '#0f172a', hoverColor: '#020617' },
        formField: { background: '#ffffff', disabledBackground: '{surface.100}', filledBackground: '{surface.50}', borderColor: '{surface.300}', hoverBorderColor: '{primary.400}', color: '#0f172a', placeholderColor: '#64748b' },
      },
      dark: {
        surface: SURFACE,
        primary: { color: '{primary.400}', contrastColor: '#0b1120', hoverColor: '{primary.300}', activeColor: '{primary.200}' },
        highlight: { background: 'rgba(99, 102, 241, 0.18)', focusBackground: 'rgba(99, 102, 241, 0.28)', color: '{primary.200}', focusColor: '{primary.100}' },
        text: { color: '#f1f5f9', hoverColor: '#ffffff', mutedColor: '#94a3b8', hoverMutedColor: '#cbd5e1' },
        content: { background: '{surface.900}', hoverBackground: '{surface.800}', borderColor: '{surface.800}', color: '#f1f5f9', hoverColor: '#ffffff' },
        formField: { background: '{surface.950}', disabledBackground: '{surface.800}', filledBackground: '{surface.800}', borderColor: '#475569', hoverBorderColor: '{primary.400}', color: '#f1f5f9', placeholderColor: '#94a3b8' },
      }
    }
  },
  extend: {
    app: {
      radiusSm: RADIUS.sm, radiusMd: RADIUS.md, radiusLg: RADIUS.lg, radiusXl: RADIUS.xl,
      fontDisplay: FONT.display, fontSans: FONT.sans, fontMono: FONT.mono
    },
    colorScheme: {
      light: {
        app: {
          bg: '{surface.50}', card: '#ffffff', elevated: '#ffffff', sunken: '{surface.100}',
          border: '{surface.200}', borderStrong: '{surface.300}',
          text: '#0f172a', muted: '#475569',
          focus: '{primary.700}', accentText: '{primary.700}', accentSoft: 'rgba(67, 56, 202, 0.08)',
          ai: AI.light, aiSoft: AI.lightSoft,
          shadowSm: '0 1px 2px rgba(15, 23, 42, 0.05), 0 1px 3px rgba(15, 23, 42, 0.04)',
          shadowLg: '0 20px 44px -12px rgba(15, 23, 42, 0.14), 0 4px 12px rgba(15, 23, 42, 0.05)',
          glass: 'rgba(250, 249, 246, 0.88)', scrim: 'rgba(15, 23, 42, 0.45)'
        }
      },
      dark: {
        app: {
          bg: '{surface.950}', card: '{surface.900}', elevated: '{surface.800}', sunken: '#070b14',
          border: '{surface.800}', borderStrong: '{surface.700}',
          text: '#f1f5f9', muted: '#94a3b8',
          focus: '{primary.400}', accentText: '{primary.300}', accentSoft: 'rgba(129, 140, 248, 0.14)',
          ai: AI.dark, aiSoft: AI.darkSoft,
          shadowSm: '0 1px 2px rgba(0, 0, 0, 0.45)',
          shadowLg: '0 24px 48px -12px rgba(0, 0, 0, 0.72), 0 2px 8px rgba(0, 0, 0, 0.4)',
          glass: 'rgba(11, 17, 32, 0.84)', scrim: 'rgba(0, 0, 0, 0.65)'
        }
      }
    }
  },
  components: {
    button: {
      root: { borderRadius: RADIUS.sm, paddingX: '1.05rem', paddingY: '0.58rem', label: { fontWeight: '600' } },
      colorScheme: {
        light: {
          root: { warn: { background: '#ea580c', hoverBackground: '#c2410c', activeBackground: '#9a3412', borderColor: '#ea580c', hoverBorderColor: '#c2410c', activeBorderColor: '#9a3412', color: '#ffffff', hoverColor: '#ffffff', activeColor: '#ffffff' } },
          outlined: { primary: { color: '{app.accentText}' }, secondary: { color: '{app.text}' } }
        },
        dark: {
          root: { warn: { background: '#fb923c', hoverBackground: '#fdba74', activeBackground: '#f97316', borderColor: '#fb923c', hoverBorderColor: '#fdba74', activeBorderColor: '#f97316', color: '#0f172a', hoverColor: '#0f172a', activeColor: '#0f172a' } },
          outlined: { primary: { color: '{app.accentText}' }, secondary: { color: '{app.text}' } }
        }
      }
    },
    dialog: { root: { borderRadius: RADIUS.lg } },
    paginator: { root: { background: 'transparent' } },
    tag: { root: { fontWeight: '600', fontSize: '0.75rem' } }
  }
});
