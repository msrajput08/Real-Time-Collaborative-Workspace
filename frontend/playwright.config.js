import {defineConfig} from '@playwright/test';
export default defineConfig({testDir:'./e2e',timeout:90000,workers:1,use:{baseURL:process.env.E2E_URL||'http://localhost:3000',actionTimeout:10000,navigationTimeout:20000,trace:'retain-on-failure',screenshot:'only-on-failure',viewport:{width:1440,height:900}},reporter:[['list'],['html',{open:'never'}]]});
