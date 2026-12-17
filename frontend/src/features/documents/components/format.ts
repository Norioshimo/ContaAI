const decimal = new Intl.NumberFormat('es', { maximumFractionDigits: 1 })

export function formatFileSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${decimal.format(bytes / 1024)} KB`
  return `${decimal.format(bytes / (1024 * 1024))} MB`
}
