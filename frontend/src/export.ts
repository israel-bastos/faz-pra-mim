export function formatSongTitleForPrint(title: string, locale: string): string {
  return title.toLocaleLowerCase(locale).replace(
    /[\p{L}\p{N}][\p{L}\p{M}\p{N}]*(?:['’][\p{L}\p{M}\p{N}]+)*/gu,
    word => word.replace(/^\p{L}/u, initial => initial.toLocaleUpperCase(locale)),
  );
}

export function downloadText(content: string, name: string) {
  const url = URL.createObjectURL(new Blob(['\ufeff', content], { type: 'text/plain;charset=utf-8' }));
  const link = document.createElement('a');
  link.href = url;
  link.download = name;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

export function printSetlist(content: string, title: string, locale: string) {
  const popup = window.open('', '_blank', 'width=800,height=900');
  if (!popup) throw new Error('export.popup_blocked');
  const escaped = content.replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]!);
  const escapedTitle = title.replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]!);
  popup.document.write('<!doctype html><html lang="' + locale + '"><head><meta charset="UTF-8"><title>' + escapedTitle + '</title><style>body{font:15px/1.7 system-ui,sans-serif;color:#253a34;padding:40px}h1{font-size:28px}pre{white-space:pre-wrap;font-family:inherit}@media print{body{padding:0}}</style></head><body><h1>' + escapedTitle + '</h1><pre>' + escaped + '</pre></body></html>');
  popup.document.close();
  popup.focus();
  popup.print();
}
