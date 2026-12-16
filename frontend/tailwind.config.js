/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          orange: '#f97316',
          navy: '#0f172a',
        },
      },
    },
  },
  plugins: [],
};
