# Vedat: offline map device test

A throwaway test package for the emulator in GitHub Actions ("Cevrimdisi Harita Testi"). It is NOT the
Vedat app: it holds only the map, offline map and GPS code with the app's own pages, under another
package name. It is built on the runner, never uploaded or published.
The workflow copies the sources and pages from the app into `build/vedat` before building.
