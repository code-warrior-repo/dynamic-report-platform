import {test} from 'node:test';
import assert from 'node:assert/strict';
import {destination,pageKind,loginUrl} from '../src/features/auth/authRoutes.mjs';
test('post-login destinations are restricted to local application routes',()=>{
 for(const unsafe of [null,undefined,'https://example.org','//example.org','/\\example.org','/admin/../','/admin/?x=1','javascript:alert(1)','/login/'])assert.equal(destination(unsafe),'/');
 assert.equal(destination('/admin/'),'/admin/');assert.equal(destination('/admin'),'/admin/');
});
test('static export route aliases are classified consistently',()=>{
 for(const p of ['/login','/login/','/login/index.html'])assert.equal(pageKind(p),'login');
 for(const p of ['/admin','/admin/','/admin/index.html'])assert.equal(pageKind(p),'admin');
 for(const p of ['/access-denied','/access-denied/','/access-denied/index.html'])assert.equal(pageKind(p),'denied');
 assert.equal(pageKind('/'),'portal');
});
test('expired session preserves only an allowed destination',()=>{
 assert.equal(loginUrl('/admin/',true),'/login/?next=%2Fadmin%2F&expired=1');
 assert.equal(loginUrl('//example.org'),'/login/?next=%2F');
});
