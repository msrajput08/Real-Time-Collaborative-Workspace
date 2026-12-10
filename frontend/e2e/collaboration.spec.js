import {test,expect} from '@playwright/test';
test('two independent browsers share tasks, comments and chat',async({browser})=>{
 const a=await browser.newContext(),b=await browser.newContext();const pa=await a.newPage(),pb=await b.newPage();
 const suffix=Date.now();
 async function register(page,name){
  await page.goto('/register');await page.getByLabel('Full name').fill(name);await page.getByLabel('Email').fill(name.toLowerCase()+suffix+'@example.test');await page.getByLabel('Password',{exact:true}).fill('portfolio-test-password');await page.getByRole('button',{name:'Create account'}).click();await expect(page.getByRole('heading',{name:'Hello, '+name})).toBeVisible();
 }
 try{
  await register(pa,'Alice');await register(pb,'Bob');
  await pa.goto('/workspaces');await pa.getByRole('button',{name:'+ New workspace'}).click();await pa.getByLabel('Name',{exact:true}).fill('Engineering '+suffix);await pa.getByLabel('Description').fill('Browser integration test');await pa.getByRole('button',{name:'Create workspace'}).click();
  await expect(pa.getByRole('heading',{name:'Engineering '+suffix})).toBeVisible();const workspaceUrl=pa.url();
  await pa.getByRole('link',{name:'Members',exact:true}).click();await pa.getByRole('button',{name:'Generate invitation'}).click();const invite=pa.locator('.notice code');await expect(invite).toBeVisible();const code=await invite.textContent();
  await pb.goto('/workspaces');await pb.getByRole('button',{name:'Join workspace'}).click();await pb.getByLabel('Invitation code').fill(code);await pb.getByRole('button',{name:'Join',exact:true}).click();await expect(pb.getByRole('heading',{name:'Engineering '+suffix})).toBeVisible();
  await pa.getByRole('link',{name:'Projects',exact:true}).click();await pa.getByRole('button',{name:'+ New project'}).click();await pa.getByLabel('Name',{exact:true}).fill('Release board');await pa.getByRole('button',{name:'Save',exact:true}).click();await expect(pa.getByRole('heading',{name:'Release board'})).toBeVisible();
  const projectUrl=pa.url();await pb.goto(projectUrl);await expect(pb.getByRole('heading',{name:'Release board'})).toBeVisible();
  await expect(pa.getByText('Live updates',{exact:true})).toBeVisible();await expect(pb.getByText('Live updates',{exact:true})).toBeVisible();
  await pa.getByRole('button',{name:'+ New task'}).click();await pa.getByLabel('Task title').fill('Implement API');await pa.getByRole('dialog').getByRole('combobox',{name:'Assignee',exact:true}).selectOption({label:'Bob'});await pa.getByRole('button',{name:'Create task',exact:true}).click();
  await expect(pb.getByRole('button',{name:'Implement API',exact:true})).toBeVisible({timeout:15000});
  await pa.getByRole('button',{name:'+ New task'}).click();await pa.getByLabel('Task title').fill('Write tests');await pa.getByRole('dialog').getByRole('combobox',{name:'Priority',exact:true}).selectOption('HIGH');await pa.getByRole('button',{name:'Create task',exact:true}).click();await expect(pb.getByRole('button',{name:'Write tests',exact:true})).toBeVisible();
  const handle=pa.getByRole('button',{name:'Drag Implement API',exact:true});
  const target=pa.locator('.column').filter({has:pa.getByRole('heading',{name:'In progress',exact:true})});
  await handle.scrollIntoViewIfNeeded();await target.scrollIntoViewIfNeeded();
  const from=await handle.boundingBox(),to=await target.boundingBox();
  if(!from||!to)throw new Error('Kanban drag source or target is not visible');
  await pa.mouse.move(from.x+from.width/2,from.y+from.height/2);
  await pa.mouse.down();
  await pa.mouse.move(from.x+from.width/2+12,from.y+from.height/2,{steps:4});
  await pa.mouse.move(to.x+to.width/2,to.y+105,{steps:18});
  await pa.mouse.up();
  const inProgress=pb.locator('.column').filter({has:pb.getByRole('heading',{name:'In progress',exact:true})});
  await expect(inProgress.getByRole('button',{name:'Implement API',exact:true})).toBeVisible({timeout:15000});
  await pa.getByRole('button',{name:'Implement API',exact:true}).click();await pb.getByRole('button',{name:'Implement API',exact:true}).click();
  await pa.getByRole('dialog').getByRole('textbox',{name:'Add a comment…',exact:true}).fill('Ready for review');await pa.getByRole('button',{name:'Comment',exact:true}).click();await expect(pb.getByText('Ready for review',{exact:true})).toBeVisible({timeout:15000});
  await pa.getByRole('button',{name:'Close',exact:true}).click();await pb.getByRole('button',{name:'Close',exact:true}).click();
  await pa.screenshot({path:'test-results/kanban.png',fullPage:true});await pa.goto(workspaceUrl);await expect(pa.getByRole('heading',{name:'Engineering '+suffix})).toBeVisible();await expect(pa.getByText('Task distribution',{exact:true})).toBeVisible();await pa.screenshot({path:'test-results/workspace.png',fullPage:true});
  await pa.getByRole('link',{name:/Team chat/}).click();await pb.goto(workspaceUrl);await pb.getByRole('link',{name:/Team chat/}).click();await pa.getByLabel('Write a message…').fill('Ship it');await pa.getByRole('button',{name:'Send',exact:true}).click();await expect(pb.getByText('Ship it',{exact:true})).toBeVisible({timeout:15000});await pb.reload();await expect(pb.getByText('Ship it',{exact:true})).toBeVisible();await pb.screenshot({path:'test-results/chat.png',fullPage:true});
 }finally{await Promise.allSettled([a.close(),b.close()]);}
});
