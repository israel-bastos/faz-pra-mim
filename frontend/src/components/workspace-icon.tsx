import type { SVGProps } from 'react';

const paths = {
  loader: 'M12 3a9 9 0 1 1-9 9',
  retry: 'M3 10a9 9 0 1 1 2 8 M3 4v6h6',
  check: 'M5 12l4 4L19 6',
  warning: 'M12 3L2 21h20L12 3z M12 9v5 M12 18h.01',
  library: 'M4 4h6v16H4z M14 4h6v16h-6z M7 8v5 M17 8v5',
  list: 'M9 5h11 M9 12h11 M9 19h11 M4 5h.01 M4 12h.01 M4 19h.01',
  music: 'M9 18V5l11-2v13 M9 8l11-2 M9 18c0 1.7-1.6 3-3.5 3S2 20 2 18.5 3.6 16 5.5 16 9 16.5 9 18z M20 16c0 1.7-1.6 3-3.5 3S13 18 13 16.5 14.6 14 16.5 14 20 14.5 20 16z',
  plus: 'M12 5v14 M5 12h14',
  upload: 'M12 16V3 M7 8l5-5 5 5 M4 16v5h16v-5',
  edit: 'M14 5l5 5 M4 20l5-1L21 7a2 2 0 0 0-5-5L4 14z',
  trash: 'M3 6h18 M9 6V3h6v3 M5 6l1 15h12l1-15 M10 10v7 M14 10v7',
  arrow: 'M5 12h14 M14 7l5 5-5 5',
  up: 'M12 19V5 M6 11l6-6 6 6',
  down: 'M12 5v14 M6 13l6 6 6-6',
  close: 'M6 6l12 12 M6 18L18 6',
  print: 'M7 8V3h10v5 M7 17H4V9h16v8h-3 M7 14h10v7H7z',
};

export function WorkspaceIcon({ name, ...props }: SVGProps<SVGSVGElement> & { name: keyof typeof paths }) {
  return <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props}><path d={paths[name]} /></svg>;
}
