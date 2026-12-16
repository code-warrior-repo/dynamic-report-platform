import {defineConfig} from '@playwright/test';
export default defineConfig({
 testDir:'./tests',testMatch:'**/*.spec.mjs',fullyParallel:false,workers:1,
 retries:0,timeout:45000,reporter:[['list'],['html',{open:'never'}]],
 use:{baseURL:'http://localhost:18080',browserName:'chromium',trace:'retain-on-failure',screenshot:'only-on-failure'},
 webServer:{command:'node tests/start-jar.mjs',url:'http://localhost:18080/login/',timeout:120000,reuseExistingServer:false}
});
