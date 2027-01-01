import {test} from 'node:test'
import assert from 'node:assert/strict'
import {canCancel,nextStatus,validCoordinates,statusLabel,money} from '../src/types.ts'
test('lifecycle actions only appear in valid states',()=>{assert.equal(nextStatus('ACCEPTED'),'PICKED_UP');assert.equal(nextStatus('PICKED_UP'),'IN_TRANSIT');assert.equal(nextStatus('IN_TRANSIT'),'DELIVERED');assert.equal(nextStatus('PENDING'),undefined);assert.equal(nextStatus('DELIVERED'),undefined);assert.equal(canCancel('ACCEPTED'),true);assert.equal(canCancel('IN_TRANSIT'),false)})
test('GPS validation and display',()=>{assert.equal(validCoordinates(90,180),true);assert.equal(validCoordinates(91,0),false);assert.equal(validCoordinates(0,Infinity),false);assert.equal(statusLabel('IN_TRANSIT'),'In transit');assert.match(money(900),/900/)})
