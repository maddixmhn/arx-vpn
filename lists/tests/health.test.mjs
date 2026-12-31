import test from 'node:test';
import assert from 'node:assert/strict';
import {judge,sample} from '../health.mjs';
const now=Date.parse('2026-12-31T12:00:00Z'),row=x=>({url:'u',servers:50,tried:24,works:0,...x});
test('one bad look does not hide a source, a second one five hours later does',()=>{
 const first=judge(row(),undefined,now);assert.equal(first.state,'unsure');
 assert.equal(judge(row(),first,now+36e5).state,'unsure');
 assert.equal(judge(row(),first,now+6*36e5).state,'silent');
});
test('a source that works again is shown again and forgets the past',()=>{
 const back=judge(row({works:1}),{since:'2026-12-01T00:00:00Z',state:'silent'},now);
 assert.equal(back.state,'works');assert.equal(back.since,undefined);
});
test('a format we cannot read is not called dead',()=>{
 assert.equal(judge(row({servers:0,tried:0,empty:false}),{since:'2026-12-01T00:00:00Z'},now).state,'unsure');
 assert.equal(judge(row({servers:3,tried:3}),{since:'2026-12-01T00:00:00Z'},now).state,'unsure');
});
test('a source that cannot be reached for long is hidden',()=>assert.equal(judge(row({servers:0,tried:0,error:true}),{since:'2026-12-30T00:00:00Z'},now).state,'silent'));
test('the sample has no double entries',()=>{const s=sample([1,2,3,4,5],3);assert.equal(new Set(s).size,3);});
