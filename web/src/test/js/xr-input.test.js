const test=require('node:test');
const assert=require('node:assert/strict');
const {brachiQuestButtons}=require('../../main/webapp/xr.js');
const source=(values=[],pressed=[])=>({gamepad:{buttons:values.map((value,i)=>({value,pressed:pressed.includes(i)}))}});
test('Quest side squeeze accepts the analog value even when pressed is false',()=>{
    assert.equal(brachiQuestButtons(source([0,.6]),false,false).grip,true);
    assert.equal(brachiQuestButtons(source([0,.2]),false,true).grip,false);
    assert.equal(brachiQuestButtons(source([0,.35]),false,true).grip,true);
    assert.equal(brachiQuestButtons(source([0,.35]),false,false).grip,false);
});
test('squeeze event works without a Gamepad or pressed flag',()=>{
    assert.equal(brachiQuestButtons({},true,false).grip,true);
    assert.equal(brachiQuestButtons({},false,false).grip,false);
    assert.equal(brachiQuestButtons(source([0,0],[1]),false,false).grip,true);
});
test('X/A alternative and index trigger remain independent',()=>{
    let b=brachiQuestButtons(source([0,0,0,0,1]),false,false);
    assert.equal(b.grip,true);assert.equal(b.toe,false);assert.equal(b.restart,false);
    b=brachiQuestButtons(source([1,0,0,1,0]),false,false);
    assert.equal(b.grip,false);assert.equal(b.toe,true);assert.equal(b.restart,true);
});
test('two controllers retain independently sampled squeeze states',()=>{
    let l=brachiQuestButtons(source([0,.7]),false,false);
    let r=brachiQuestButtons(source([0,0]),false,false);
    assert.equal(l.grip,true);assert.equal(r.grip,false);
    r=brachiQuestButtons(source([0,.7]),false,r.squeeze);
    assert.equal(l.grip,true);assert.equal(r.grip,true);
    l=brachiQuestButtons(source([0,0]),false,l.squeeze);
    assert.equal(l.grip,false);assert.equal(r.grip,true);
});
