export function optimizeImageUrl(url: string | undefined | null, width = 720): string {
  if (!url) {
    return (
      'data:image/svg+xml;utf8,' +
      encodeURIComponent(
        `<svg xmlns="http://www.w3.org/2000/svg" width="600" height="600" viewBox="0 0 600 600"><rect width="600" height="600" fill="#F1EAE0"/><text x="50%" y="50%" dominant-baseline="middle" text-anchor="middle" fill="#8D7F73" font-family="sans-serif" font-size="22">Makerly Craft</text></svg>`,
      )
    );
  }
  if (url.includes('res.cloudinary.com') && url.includes('/upload/') && !url.includes('/upload/f_auto')) {
    return url.replace('/upload/', `/upload/f_auto,q_auto,w_${width}/`);
  }
  return url;
}
