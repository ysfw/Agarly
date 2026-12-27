/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/**/*.{html,ts}",
  ],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"DM Sans"', 'ui-sans-serif', 'system-ui', '-apple-system', 'sans-serif'],
      },
      colors: {
        brand: {
          50: '#EEF2FF',
          100: '#E0E7FF',
          200: '#C7D2FE',
          400: '#5C6BC0',
          600: '#3949AB',
          700: '#303F9F',
          900: '#1A237E',
        },
        surface: '#F7F8FA',
        accent: {
          amber: '#D97706',
          green: '#059669',
        },
      },
    },
  },
  plugins: [],
};
