/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/**/*.{html,ts}",
  ],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#E8EAF6',
          100: '#C5CAE9',
          200: '#9FA8DA',
          400: '#5C6BC0',
          600: '#3949AB',
          700: '#303F9F',
          900: '#1A237E',
        },
        surface: '#F5F7FA',
        accent: {
          amber: '#FFB300',
          green: '#4CAF50',
        },
      },
    },
  },
  plugins: [],
};
