import type { Config } from 'tailwindcss';

const config: Config = {
  content: [
    './pages/**/*.{js,ts,jsx,tsx,mdx}',
    './components/**/*.{js,ts,jsx,tsx,mdx}',
    './app/**/*.{js,ts,jsx,tsx,mdx}',
    './context/**/*.{js,ts,jsx,tsx,mdx}',
    './hooks/**/*.{js,ts,jsx,tsx,mdx}',
    './lib/**/*.{js,ts,jsx,tsx,mdx}',
  ],
  theme: {
    extend: {
      screens: {
        shell: '820px',
      },
      fontFamily: {
        sans:  ['var(--font-inter)', 'system-ui', 'sans-serif'],
        space: ['var(--font-space)', 'system-ui', 'sans-serif'],
        mono:  ['var(--font-mono)', 'monospace'],
        display: ['var(--font-display)', 'Anton', 'Impact', 'Arial Narrow', 'sans-serif'],
      },
      colors: {
        bg:            '#030407',
        surface:       '#06080D',
        surface2:      '#0E121B',
        card:          '#0A0D14',
        card2:         '#0E121B',
        border:        'rgba(255,255,255,.08)',
        inner:         '#0A0D14',
        'hover-border':'rgba(255,255,255,.14)',
        'row-hover':   '#0E121B',
        primary:       '#D4FF24',
        'primary-lt':  '#D4FF24',
        'primary-hover':'#C4F01F',
        'primary-active':'#B0D51A',
        signal:        '#1558C9',
        'signal-tint': '#4F8BFF',
        teal:          '#3EE08F',
        amber:         '#FFB020',
        success:       '#3EE08F',
        'success-lt':  '#6EF0AE',
        error:         '#FF7A7A',
        text:          '#F4F6FA',
        muted:         '#B8C0CC',
        dim:           '#9AA3B2',
        hint:          '#7D8696',
        deco:          '#5F6878',
      },
      maxWidth: {
        content:  '1060px',
        score:    '900px',
        settings: '760px',
        marketing:'1100px',
      },
    },
  },
  plugins: [],
};

export default config;
