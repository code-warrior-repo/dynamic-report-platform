// Only application-owned destinations may be used after authentication.
export function destination(value) {
  return value === '/admin/' || value === '/admin' ? '/admin/' : '/';
}
export function pageKind(path) {
  if (['/login','/login/','/login/index.html'].includes(path)) return 'login';
  if (['/access-denied','/access-denied/','/access-denied/index.html'].includes(path)) return 'denied';
  if (['/admin','/admin/','/admin/index.html'].includes(path)) return 'admin';
  return 'portal';
}
export function loginUrl(path, expired=false) {
  return '/login/?'+new URLSearchParams({next:destination(path),...(expired?{expired:'1'}:{})});
}
