import {test} from 'node:test';
import assert from 'node:assert/strict';
import {fresh,migrate,validateBackup} from '../web/core.js';
test('appearance migrates old backups without changing their ringtone or records',()=>{
 const original=fresh();delete original.settings.appearance;original.settings.toneUri='content://media/external/audio/media/77';original.settings.toneName='Original phone tone';
 const restored=validateBackup(original);assert.equal(restored.settings.appearance,'system');assert.equal(restored.settings.toneUri,original.settings.toneUri);assert.equal(restored.settings.toneName,original.settings.toneName);assert.deepEqual(restored.logs,original.logs);
});
test('day and night choices survive backup restore while malformed preferences fall back',()=>{
 for(const mode of ['day','night','system']){const s=fresh();s.settings.appearance=mode;assert.equal(validateBackup(JSON.parse(JSON.stringify(s))).settings.appearance,mode)}
 const s=fresh();s.settings.appearance={bad:true};assert.equal(migrate(s).settings.appearance,'system');
});
