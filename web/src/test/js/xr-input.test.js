const test=require('node:test');
const assert=require('node:assert/strict');
const {brachiQuestButtons,brachiQuestSample}=require('../../main/webapp/xr.js');
const source=(values=[],pressed=[])=>({gamepad:{buttons:values.map((value,i)=>({value,pressed:pressed.includes(i)}))}});
test('Quest side squeeze accepts analog value even when pressed is false',()=>{
    assert.equal(brachiQuestButtons(source([0,.6]),false,false).grip,true);
    assert.equal(brachiQuestButtons(source([0,.2]),false,true).grip,false);
    assert.equal(brachiQuestButtons(source([0,.35]),false,true).grip,true);
    assert.equal(brachiQuestButtons(source([0,.35]),false,false).grip,false);
});
test('squeeze or select event works without a Gamepad or pressed flag',()=>{
    assert.equal(brachiQuestButtons({},true,false).grip,true);
    assert.equal(brachiQuestButtons({},false,false,true).grip,true);
    assert.equal(brachiQuestButtons({},false,false,false).known,true);
    assert.equal(brachiQuestButtons({},false,false,false).grip,false);
    assert.equal(brachiQuestButtons({},undefined,false,undefined).known,false);
});
test('index trigger grabs and X/A controls feet independently',()=>{
    let b=brachiQuestButtons(source([0,0,0,0,1]),false,false);
    assert.equal(b.grip,false);assert.equal(b.toe,true);assert.equal(b.restart,false);
    b=brachiQuestButtons(source([1,0,0,1,0]),false,false);
    assert.equal(b.grip,true);assert.equal(b.toe,false);assert.equal(b.restart,true);
});
test('independent left and right trigger states',()=>{
    let l=brachiQuestButtons(source([0,.7]),false,false);
    let r=brachiQuestButtons(source([1,0]),false,false);
    assert.equal(l.grip,true);assert.equal(r.grip,true);
    l=brachiQuestButtons(source([0,0]),false,l.squeeze);
    assert.equal(l.grip,false);assert.equal(r.grip,true);
});
test('null pose still forwards the held and released button',()=>{
    const calls=[],bridge={hand:(...args)=>calls.push(args)};
    brachiQuestSample(bridge,1,null,brachiQuestButtons(source([1,0]),false,false),false);
    brachiQuestSample(bridge,1,null,brachiQuestButtons(source([0,0]),false,false),false);
    assert.deepEqual(calls,[[1,0,0,0,false,true,true,false],[1,0,0,0,false,true,false,false]]);
});
test('emulated position is ignored, but real pose and face button reach Java',()=>{
    const calls=[],bridge={hand:(...args)=>calls.push(args)};
    const pose={transform:{position:{x:1,y:2,z:3}},emulatedPosition:true};
    const b=brachiQuestButtons(source([0,.8,0,0,1]),false,false);
    brachiQuestSample(bridge,0,pose,b,false);
    pose.emulatedPosition=false;
    brachiQuestSample(bridge,0,pose,b,true);
    assert.deepEqual(calls,[[0,0,0,0,false,true,true,true],[0,1,2,3,true,true,true,false]]);
});
