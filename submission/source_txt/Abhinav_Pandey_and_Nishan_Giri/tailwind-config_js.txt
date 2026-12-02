/**
 * Tailwind settings for the saved tailwind.js: the colour names point at the variables in
 * css/theme.css, so bg-primary, text-muted-foreground and the rest follow the theme and switch
 * by themselves in dark mode. Loaded right after tailwind.js, as a plain script.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
const token = (name) => `hsl(var(--${name}) / <alpha-value>)`

tailwind.config = {
  darkMode: 'media',
  theme: {
    extend: {
      colors: {
        border: token('border'),
        input: token('input'),
        ring: token('ring'),
        background: token('background'),
        foreground: token('foreground'),
        card: { DEFAULT: token('card'), foreground: token('card-foreground') },
        muted: { DEFAULT: token('muted'), foreground: token('muted-foreground') },
        primary: { DEFAULT: token('primary'), foreground: token('primary-foreground') },
        secondary: { DEFAULT: token('secondary'), foreground: token('secondary-foreground') },
        accent: { DEFAULT: token('accent'), foreground: token('accent-foreground') },
        warning: { DEFAULT: token('warning'), foreground: token('warning-foreground') },
        destructive: { DEFAULT: token('destructive'), foreground: token('destructive-foreground') },
        link: token('link'),
      },
      borderRadius: {
        lg: 'var(--radius)',
        md: 'calc(var(--radius) - 2px)',
        sm: 'calc(var(--radius) - 4px)',
      },
    },
  },
}
