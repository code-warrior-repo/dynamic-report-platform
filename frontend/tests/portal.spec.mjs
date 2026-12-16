import {test,expect} from '@playwright/test';
async function signIn(page,username,password){await page.getByLabel('Username').fill(username);await page.getByLabel('Password',{exact:true}).fill(password);await page.getByRole('button',{name:'Sign in',exact:true}).click();}
async function mutation(request,path,method='POST',data){const token=await (await request.get('/api/auth/csrf')).json();return request.fetch(path,{method,headers:{[token.header]:token.csrf},...(data===undefined?{}:{data})});}
test('anonymous root and direct admin route redirect to real login page',async({page})=>{
 await page.goto('/');await expect(page).toHaveURL(/\/login\//);await expect(page.getByRole('heading',{name:'Welcome back'})).toBeVisible();
 await page.goto('/admin/');await expect(page).toHaveURL(/\/login\/\?next=%2Fadmin%2F/);await expect(page.getByRole('button',{name:'Sign in'})).toBeVisible();
 expect((await page.request.get('/api/admin/reports')).status()).toBe(401);
});
test('invalid password, admin deep link, reload and sign out',async({page})=>{
 await page.goto('/admin/');await signIn(page,'admin','incorrect');await expect(page.getByRole('alert')).toContainText('Invalid username or password');
 await signIn(page,'admin','admin-demo');await expect(page).toHaveURL(/\/admin\/$/);await expect(page.getByRole('link',{name:'Administration'})).toBeVisible();
 await page.reload();await expect(page.getByRole('link',{name:'Administration'})).toBeVisible();await page.getByRole('button',{name:'Sign out'}).click();await expect(page).toHaveURL(/\/login\//);expect((await page.request.get('/api/session')).status()).toBe(401);
});
test('reporter cannot administer or bypass role checks',async({page})=>{
 await page.goto('/login/');await signIn(page,'reporter','user-demo');await expect(page.getByRole('heading',{name:'Report Portal'})).toBeVisible();await expect(page.getByRole('link',{name:'Administration'})).toHaveCount(0);
 expect((await page.request.get('/api/admin/reports')).status()).toBe(403);expect((await mutation(page.request,'/api/admin/publish?id=orders%3Aorders')).status()).toBe(403);
 await page.goto('/admin/index.html');await expect(page).toHaveURL(/\/access-denied\/$/);await expect(page.getByRole('heading',{name:'403 — Access Denied'})).toBeVisible();
 await page.getByRole('link',{name:'Back to Report Portal'}).click();await expect(page.getByRole('heading',{name:'Report Portal'})).toBeVisible();
});
test('session expiration redirects to login and unsafe return URL stays local',async({page})=>{
 await page.goto('/login/?next=https%3A%2F%2Fexample.org');await signIn(page,'reporter','user-demo');await expect(page.getByRole('heading',{name:'Report Portal'})).toBeVisible();expect(new URL(page.url()).pathname).toBe('/');
 await page.context().clearCookies();await page.reload();await expect(page).toHaveURL(/\/login\//);await expect(page.getByRole('button',{name:'Sign in'})).toBeVisible();
});
test('discovery, publication, reporter default format, validation and real CSV download',async({page})=>{
 await page.goto('/login/');await signIn(page,'admin','admin-demo');await expect(page.getByRole('heading',{name:'Report Portal'})).toBeVisible();
 expect((await mutation(page.request,'/api/admin/refresh?id=orders')).ok()).toBeTruthy();
 const id='orders%3Aorders';const draft={enabled:false,name:'Order detail',groups:[],fields:{},formats:['application/json','text/csv'],defaultFormat:'text/csv',rules:[]};
 expect((await mutation(page.request,'/api/admin/config?id='+id,'PUT',draft)).ok()).toBeTruthy();
 expect((await (await page.request.get('/api/reports')).json()).some(x=>x.report.id==='orders:orders')).toBe(false);
 expect((await mutation(page.request,'/api/admin/publish?id='+id)).ok()).toBeTruthy();
 await page.getByRole('button',{name:'Sign out'}).click();await expect(page).toHaveURL(/\/login\//);await signIn(page,'reporter','user-demo');await expect(page.getByRole('heading',{name:'Report Portal'})).toBeVisible();
 await expect(page.getByRole('combobox',{name:'Download format'})).toHaveText('CSV');
 await page.getByRole('button',{name:'Download Report'}).click();await expect(page.getByRole('alert')).toContainText(/required/i);
 await page.locator('input[type=date]').first().fill('2025-01-01');
 const pending=page.waitForEvent('download');await page.getByRole('button',{name:'Download Report'}).click();const download=await pending;expect(download.suggestedFilename()).toBe('report.csv');expect(await download.failure()).toBeNull();
});
