/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        gamlp: {
          primary: '#0f2942',
          secondary: '#1b4965',
          accent: '#00a3e0',
          gold: '#c99700',
          light: '#f4f7f6',
          dark: '#0a192f'
        }
      }
    },
  },
  plugins: [],
}
