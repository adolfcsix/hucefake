import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'
const base=process.env.HUCE_TEST_URL
assert.ok(base && ['127.0.0.1','localhost'].includes(new URL(base).hostname),'Use a disposable local demo database')
async function account(role,username){
 let cookie='',csrf=''
 async function send(path,method='GET',body,key=randomUUID()){
  const headers={Cookie:cookie,Accept:'application/json'}
  if(method!=='GET')Object.assign(headers,{'X-CSRF-Token':csrf,'Idempotency-Key':key,'Content-Type':'application/json'})
  const r=await fetch(new URL('/api'+path,base),{method,headers,body:body===undefined?undefined:JSON.stringify(body)})
  cookie=r.headers.getSetCookie()[0]?.split(';')[0]??cookie
  const data=r.status===204?null:await r.json()
  return {status:r.status,data}
 }
 async function call(path,method='GET',body,status=200,key){
  const r=await send(path,method,body,key);assert.equal(r.status,status,path+' '+JSON.stringify(r.data));return r.data
 }
 csrf=(await call('/csrf')).token
 const user=await call(username?'/auth/login':'/auth/demo-login','POST',username?{username,password:'Fm05Demo@2026'}:{role})
 assert.equal(user.role,role)
 return {call,send,user}
}
const staff=await account('STAFF'),other=await account('STAFF','daotao2'),manager=await account('MANAGER'),lecturer=await account('LECTURER'),student=await account('STUDENT')
const catalog=await staff.call('/catalog')
const sem=catalog.semesters[0],subject=catalog.subjects.find(s=>s.code==='CSDL')
assert.match(sem.start_date,/^\d{4}-\d{2}-\d{2}$/)
const term='?semesterId='+sem.id
const list='/course-sections'+term
const form={semesterId:sem.id,subjectId:subject.id,code:'QA.SPRING',capacity:30,sessionsPerWeek:1,periodsPerSession:2,requiredRoomType:'COMPUTER_LAB',startDate:sem.start_date,endDate:sem.end_date}
const before=await staff.call(list)
assert.equal(before.length,3,'Fresh demo must have original three draft sections')
assert.ok(before.every(x=>x.status==='DRAFT' && x.staff_id && x.group_ids.length===1))
await lecturer.call(list,'GET',undefined,403)
await student.call(list,'GET',undefined,403)
await manager.call('/course-sections','POST',form,403)
await other.call('/course-sections','POST',form,403)
await staff.call('/course-sections','POST',{...form,capacity:0},400)
const key=randomUUID()
const [created, concurrentReplay]=await Promise.all([
  staff.call('/course-sections','POST',form,201,key),
  staff.call('/course-sections','POST',form,201,key)
])
assert.deepEqual(concurrentReplay,created)
assert.deepEqual(await staff.call('/course-sections','POST',form,201,key),created)
await staff.call('/course-sections','POST',{...form,code:'QA.DIFFERENT'},409,key)
await staff.call('/course-sections','POST',form,409)
let rows=await staff.call(list)
assert.equal(rows.length,before.length+1)
let row=rows.find(x=>x.id===created.id)
assert.equal(row.status,'DRAFT')
assert.deepEqual(row.group_ids,[])
assert.deepEqual(row.assistant_ids,[])
assert.equal(row.scheduled,0)
assert.equal(row.subject_code,subject.code)
assert.equal(row.start_date,sem.start_date)
assert.ok((await manager.call(list)).some(x=>x.id===created.id))
assert.ok(!(await other.call(list)).some(x=>x.id===created.id))
const page=await staff.call(list+'&page=1&pageSize=1&search=QA.SPRING')
assert.equal(page.total,1);assert.equal(page.items[0].id,created.id)
assert.deepEqual((await staff.call(list+'&page=2&pageSize=1&search=QA.SPRING')).items,[])
const competingUpdates=await Promise.all([
  staff.send('/course-sections/'+created.id,'PATCH',{...form,capacity:35,version:row.version}),
  staff.send('/course-sections/'+created.id,'PATCH',{...form,capacity:35,version:row.version})
])
assert.deepEqual(competingUpdates.map(result=>result.status).sort((a,b)=>a-b),[200,409])
assert.equal(competingUpdates.find(result=>result.status===409).data.code,'VERSION_CONFLICT')
await staff.call('/course-sections/'+created.id,'PATCH',{...form,capacity:36,version:row.version},409)
row=(await staff.call(list)).find(x=>x.id===created.id)
assert.equal(row.capacity,35);assert.equal(row.version,1)
const imported={...form,code:'QA.IMPORT',semesterCode:sem.code,subjectCode:subject.code}
const importKey=randomUUID()
const invalidImport={semesterId:sem.id,rows:[imported,{...imported,code:'QA.BAD',subjectCode:'UNKNOWN'}]}
await staff.call('/course-sections/import','POST',invalidImport,400,importKey)
assert.deepEqual((await staff.call(list)).filter(x=>['QA.IMPORT','QA.BAD'].includes(x.code)),[])
const correctedImport={semesterId:sem.id,rows:[imported]}
assert.equal((await staff.call('/course-sections/import','POST',correctedImport,201,importKey)).imported,1)
assert.equal((await staff.call('/course-sections/import','POST',correctedImport,201,importKey)).imported,1)
assert.equal((await staff.call(list)).filter(x=>x.code==='QA.IMPORT').length,1)
await staff.call('/course-sections/'+created.id+'/cancel?version=0','POST',{},409)
const cancelKey=randomUUID()
await staff.call('/course-sections/'+created.id+'/cancel?version=1','POST',{},204,cancelKey)
await staff.call('/course-sections/'+created.id+'/cancel?version=1','POST',{},204,cancelKey)
assert.equal((await staff.call(list)).find(x=>x.id===created.id).status,'CANCELLED')
assert.ok((await staff.call('/schedule-patterns'+term+'&page=1&pageSize=10')).items instanceof Array)
console.log('PASS: section CRUD, cross-role visibility, scope, pagination, validation, versioning, import rollback and idempotency')

const group=catalog.groups[0], teacher=catalog.lecturers.find(x=>x.code==='GIANGVIEN'), assistant=catalog.lecturers.find(x=>x.code==='GIANGVIEN2')
const lab=catalog.rooms.find(x=>x.code==='M301'), lab2=catalog.rooms.find(x=>x.code==='M302'), lectureRoom=catalog.rooms.find(x=>x.code==='A101')
const a=(await staff.call('/course-sections','POST',{...form,code:'QA.SLOT.A',sessionsPerWeek:2},201)).id
const b=(await staff.call('/course-sections','POST',{...form,code:'QA.SLOT.B'},201)).id
const assignments='/course-sections/'+a+'/assignments'
const groups='/course-sections/'+a+'/target-groups'
await manager.call(assignments,'PUT',{staffId:teacher.id},403)
await staff.call(assignments,'PUT',{staffId:teacher.id,assistantIds:[teacher.id]},400)
await staff.call(assignments,'PUT',{staffId:teacher.id,assistantIds:[assistant.id]},204)
await staff.call(groups,'PUT',{groupIds:[group.id,group.id]},204)
await staff.call('/course-sections/'+b+'/assignments','PUT',{staffId:teacher.id},204)
await staff.call('/course-sections/'+b+'/target-groups','PUT',{groupIds:[group.id]},204)
const slot={sectionId:a,roomId:lab.id,dayOfWeek:1,periodFrom:1}
const check=async f=>staff.call('/schedule/conflicts/check','POST',f)
assert.equal((await check(slot)).valid,true)
assert.ok((await check({...slot,roomId:lectureRoom.id})).issues.some(x=>x.rule==='BR07'))
assert.ok((await check({...slot,periodFrom:6})).issues.some(x=>x.rule==='BR03'))
await other.call('/schedule/conflicts/check','POST',slot,403)
const p=(await staff.call('/schedule-patterns','POST',slot,201)).id
const clash=await check({...slot,sectionId:b})
for(const rule of ['BR04','BR05','BR06'])assert.ok(clash.issues.some(x=>x.rule===rule),rule)
assert.ok(clash.suggestions.length>0)
await staff.call('/schedule-patterns','POST',{...slot,sectionId:b},409)
assert.ok((await check({...slot,roomId:lab2.id,periodFrom:3})).issues.some(x=>x.rule==='BR09'))
await staff.call('/schedule-patterns/'+p,'PATCH',{...slot,periodFrom:2,version:0})
await staff.call('/schedule-patterns/'+p,'PATCH',{...slot,periodFrom:3,version:0},409)
const current=(await manager.call('/schedule-patterns'+term)).find(x=>x.id===p)
assert.equal(current.period_from,2);assert.equal(current.version,1)
const availabilityPath='/me/availability'+term
const avoid={dayOfWeek:7,periodFrom:14,periodTo:15,kind:'AVOID',reason:'Kiểm thử giờ không ưu tiên'}
await student.call(availabilityPath,'GET',undefined,403)
await lecturer.call('/me/availability','PUT',{semesterId:sem.id,entries:[avoid]},204)
const savedAvailability=await lecturer.call(availabilityPath)
await lecturer.call('/me/availability','PUT',{semesterId:sem.id,entries:[{...avoid,dayOfWeek:1,periodFrom:2,periodTo:3,kind:'BUSY'}]},409)
assert.deepEqual(await lecturer.call(availabilityPath),savedAvailability)
await lecturer.call('/me/availability','PUT',{semesterId:sem.id,entries:[{...avoid,periodFrom:16}]},400)
assert.deepEqual(await lecturer.call(availabilityPath),savedAvailability)
await lecturer.call('/me/availability','PUT',{semesterId:sem.id,entries:[]},204)
assert.deepEqual(await lecturer.call(availabilityPath),[])

const room={campusId:lab.campus_id,code:lab.code,name:lab.name,capacity:1,type:lab.type,status:lab.status}
await staff.call('/catalog/rooms/'+lab.id,'PUT',room,409)
assert.equal((await staff.call('/catalog')).rooms.find(x=>x.id===lab.id).capacity,lab.capacity)
const newRoom={campusId:lab.campus_id,code:'QA.SPRING.ROOM',name:'Phòng kiểm thử',capacity:40,type:'LECTURE',status:'ACTIVE'}
await manager.call('/catalog/rooms','POST',newRoom,403)
const rid=(await staff.call('/catalog/rooms','POST',newRoom,201)).id
await staff.call('/catalog/rooms/'+rid,'PUT',{...newRoom,capacity:50})
assert.equal((await manager.call('/catalog')).rooms.find(x=>x.id===rid).capacity,50)
const holiday={campusId:lab.campus_id,startDate:'2027-01-08',endDate:'2027-01-08',name:'Ngày nghỉ kiểm thử'}
const hid=(await staff.call('/catalog/holidays','POST',holiday,201)).id
await staff.call('/catalog/holidays/'+hid,'PUT',{...holiday,campusId:null,name:'Ngày nghỉ cập nhật'})
const savedHoliday=(await staff.call('/catalog')).holidays.find(x=>x.id===hid)
assert.equal(savedHoliday.name,'Ngày nghỉ cập nhật')
assert.equal(savedHoliday.campus_id,null)
await staff.call('/catalog/holidays/'+hid,'PUT',holiday)
assert.equal((await staff.call('/catalog')).holidays.find(x=>x.id===hid).campus_id,holiday.campusId)
const period={campusId:lab.campus_id,periodNo:13,shift:'EVENING',startTime:'18:30',endTime:'19:20',effectiveFrom:'2027-01-01'}
await staff.call('/catalog/periods','POST',{...period,startTime:'18:00'},400)
const pid=(await staff.call('/catalog/periods','POST',period,201)).id
const revision=(await staff.call('/catalog/periods','POST',{...period,effectiveFrom:'2099-01-02'},201)).id
const periodCatalog=(await manager.call('/catalog')).periods
assert.equal(periodCatalog.find(x=>x.id===pid).start_time,'18:30')
assert.equal(periodCatalog.find(x=>x.id===pid).effective_to,'2099-01-01')
assert.equal(periodCatalog.find(x=>x.id===revision).effective_to,null)
await staff.call('/schedule-patterns/'+p+'?version=0','DELETE',undefined,409)
await staff.call('/schedule-patterns/'+p+'?version=1','DELETE',undefined,204)
assert.ok(!(await staff.call('/schedule-patterns'+term)).some(x=>x.id===p))
console.log('PASS: assignment, target groups, room/teacher/group conflicts, scheduling, catalog mutation, rollback and cross-role refresh')

const runPath='/schedule-runs'
const params={population:24,generations:80,crossover:0.9,mutation:0.12,seed:2026}
const request={semesterId:sem.id,parameters:params}
await student.call(runPath,'POST',request,403)
await lecturer.call(runPath,'POST',request,403)
await staff.call(runPath,'POST',{...request,parameters:{...params,population:1}},400)
const missing=await staff.send(runPath,'POST',request)
assert.equal(missing.status,400)
assert.ok(missing.data.details.issues.some(x=>x.rule==='BR02'&&x.sectionCode==='QA.IMPORT'))
const importedDraft=(await staff.call(list)).find(x=>x.code==='QA.IMPORT')
await staff.call('/course-sections/'+importedDraft.id+'/assignments','PUT',{staffId:teacher.id},204)
assert.equal((await staff.call(runPath+'/active'+term)).active,false)
const runKey=randomUUID()
const queued=await staff.call(runPath,'POST',request,202,runKey)
assert.deepEqual(await staff.call(runPath,'POST',request,202,runKey),queued)
const runId=queued.id
await other.call(runPath+'/'+runId,'GET',undefined,403)
await student.call(runPath+'/'+runId,'GET',undefined,403)
let run
for(let i=0;i<180;i++){
  run=await staff.call(runPath+'/'+runId)
  if(['COMPLETED','FAILED'].includes(run.status))break
  await new Promise(resolve=>setTimeout(resolve,500))
}
assert.equal(run.status,'COMPLETED',JSON.stringify(run))
assert.equal(run.hard_violations,0,JSON.stringify(run))
assert.equal(run.parameters.seed,params.seed)
assert.ok(run.progress.length>0)
assert.ok(run.progress.every((p,i)=>i===0||p.generation>run.progress[i-1].generation))
assert.ok(Number(run.fitness)>0&&Number(run.fitness)<=1)
assert.equal((await manager.call(runPath+'/'+runId)).status,'COMPLETED')
assert.equal((await staff.call(runPath+'/active'+term)).active,false)
assert.ok((await staff.call(runPath+term+'&page=1&pageSize=10')).items.some(x=>x.id===runId))
assert.ok(!(await other.call(runPath+term)).some(x=>x.id===runId))
const items=await staff.call(runPath+'/'+runId+'/items')
const draftRows=(await staff.call(list)).filter(x=>x.status==='DRAFT')
assert.equal(items.length,draftRows.reduce((sum,x)=>sum+x.sessions_per_week-x.scheduled,0))
assert.ok(items.every(x=>x.room_code&&x.section_code&&x.violation_note===null))
const stale=(await staff.call('/course-sections','POST',{...form,code:'QA.STALE.RUN'},201)).id
await staff.call(runPath+'/'+runId+'/apply','POST',{},409)
assert.equal((await staff.call('/schedule-patterns'+term)).length,0,'Stale apply must leave no partial schedule')
await staff.call('/course-sections/'+stale+'/cancel?version=0','POST',{},204)
const applied=await staff.call(runPath+'/'+runId+'/apply','POST',{})
assert.equal(applied.status,'APPLIED');assert.equal(applied.patterns,items.length)
assert.equal((await staff.call(runPath+'/'+runId+'/apply','POST',{})).status,'APPLIED')
const patterns=await manager.call('/schedule-patterns'+term)
assert.equal(patterns.filter(x=>x.run_id===runId&&x.source==='GENETIC').length,items.length)
assert.ok((await staff.call(list)).filter(x=>x.status==='DRAFT').every(x=>x.scheduled===x.sessions_per_week))
await staff.call(runPath+'/'+runId+'/discard','POST',{},409)
await staff.call(runPath,'POST',request,409)
console.log('PASS: genetic queue, validation, scope, progress, zero hard violations, stale rollback, atomic application and replay')

const versionPath='/timetable-versions',readyPath=versionPath+'/readiness'+term
const personal='/schedule'+term+'&view=personal'
assert.equal((await student.call(personal)).length,0)
assert.equal((await lecturer.call(personal)).length,0)
const readiness=await staff.call(readyPath)
assert.equal(readiness.ready,true)
assert.equal(readiness.eligible,true)
assert.deepEqual(readiness.blockedSections,[])
await manager.call(readyPath,'GET',undefined,403)
await manager.call(versionPath,'POST',{semesterId:sem.id},403)
const v1=(await staff.call(versionPath,'POST',{semesterId:sem.id},201)).id
assert.equal((await staff.call(versionPath,'POST',{semesterId:sem.id},201)).id,v1)
await other.call(versionPath+'/'+v1+'/submit','POST',{},403)
const approval1=(await staff.call(versionPath+'/'+v1+'/submit','POST',{})).approvalId
const pending=await staff.call(readyPath)
assert.equal(pending.pending,true);assert.equal(pending.ready,false)
await staff.call('/course-sections','POST',{...form,code:'QA.LOCKED'},409)
await staff.call('/approvals/'+approval1+'/publish','POST',{},403)
await student.call('/approvals/'+approval1,'GET',undefined,403)
assert.equal((await manager.call('/approvals/'+approval1)).payload.length,items.length)
assert.equal((await manager.call(versionPath+term+'&filterStatus=SUBMITTED')).length,1)
assert.ok((await manager.call('/notifications')).some(n=>n.message.includes('chờ duyệt')))
await manager.call('/approvals/'+approval1+'/decide','POST',{decision:'RETURNED'},400)
assert.equal((await manager.call('/approvals/'+approval1+'/decide','POST',{decision:'RETURNED',reason:'Kiểm thử trả lại'})).status,'RETURNED')
assert.equal((await staff.call(readyPath)).ready,true)
assert.ok((await staff.call('/notifications')).some(n=>n.message.includes('Kiểm thử trả lại')))
await manager.call('/approvals/'+approval1+'/publish','POST',{},409)
const v2=(await staff.call(versionPath,'POST',{semesterId:sem.id},201)).id
assert.notEqual(v1,v2)
const approval2=(await staff.call(versionPath+'/'+v2+'/submit','POST',{})).approvalId
await manager.call('/approvals/'+approval2+'/apply','POST',{},409)
assert.equal((await manager.call('/approvals/'+approval2+'/decide','POST',{decision:'APPROVED'})).status,'APPROVED')
assert.equal((await student.call(personal)).length,0)
const [publication, publicationReplay]=await Promise.all([
  manager.call('/approvals/'+approval2+'/apply','POST',{}),
  manager.call('/approvals/'+approval2+'/apply','POST',{})
])
assert.deepEqual(publicationReplay,publication)
assert.equal(publication.versionId,v2)
assert.ok(publication.sessions>0)
assert.deepEqual(await manager.call('/approvals/'+approval2+'/publish','POST',{}),publication)
assert.equal((await manager.call(versionPath+term+'&filterStatus=PUBLISHED'))[0].id,v2)
assert.equal((await manager.call('/approvals/'+approval2)).status,'APPLIED')
assert.ok((await staff.call(list)).filter(x=>x.status!=='CANCELLED').every(x=>x.status==='OPEN'))
const all=await manager.call('/schedule'+term+'&view=all')
const studentRows=await student.call(personal), lecturerRows=await lecturer.call(personal)
assert.equal(all.length,publication.sessions)
assert.ok(studentRows.length>0&&studentRows.every(x=>['CSDL.01','KTPM.01'].includes(x.section_code)))
assert.ok(lecturerRows.length>0)
assert.ok(studentRows.every(x=>all.some(y=>y.id===x.id&&y.start_at===x.start_at)))
assert.ok(lecturerRows.every(x=>all.some(y=>y.id===x.id&&y.start_at===x.start_at)))
assert.match(studentRows[0].start_at,/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/)
await student.call('/schedule'+term+'&view=all','GET',undefined,403)
await student.call('/schedule/statistics'+term,'GET',undefined,403)
const hidden=(await staff.call(list)).find(x=>x.code==='MANG.01')
assert.deepEqual(await student.call('/schedule'+term+'&view=section&id='+hidden.id),[])
assert.ok((await student.call('/schedule/sections'+term+'&view=personal')).every(x=>['CSDL.01','KTPM.01'].includes(x.code)))
const stats=await manager.call('/schedule/statistics'+term)
assert.equal(stats.rooms.reduce((sum,x)=>sum+x.sessions,0),all.length)
const notifications=await student.call('/notifications?page=1&pageSize=100')
assert.equal(notifications.total,2)
const lectureNotices=await lecturer.call('/notifications')
assert.ok(lectureNotices.some(x=>x.message.includes('CSDL.01')))
await lecturer.call('/notifications/'+notifications.items[0].id+'/read','POST',{},204)
assert.equal((await student.call('/notifications')).find(x=>x.id===notifications.items[0].id).read_at,null)
await student.call('/notifications/'+notifications.items[0].id+'/read','POST',{},204)
assert.ok((await student.call('/notifications')).find(x=>x.id===notifications.items[0].id).read_at)
await student.call('/notifications/read-all','POST',{})
assert.ok((await student.call('/notifications')).every(x=>x.read_at))
console.log('PASS: approval readiness, return/resubmit, transaction lock, publish replay, four-role schedule visibility, statistics and private notifications')

const requestsPath='/session-change-requests'
const otherLecturer=await account('LECTURER','giangvien2')
const originalSessions=studentRows.filter(x=>x.section_code==='CSDL.01'&&x.status==='PLANNED')
assert.ok(originalSessions.length>=5)
const requestTarget=originalSessions[0]
const requestBody={action:'CANCEL',reason:'Kiểm thử đề nghị nghỉ'}
await otherLecturer.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,403)
await student.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,403)
const requestKey=randomUUID()
const r1=await lecturer.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,201,requestKey)
assert.deepEqual(await lecturer.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,201,requestKey),r1)
await lecturer.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,409)
assert.ok((await staff.call(requestsPath+term+'&page=1&pageSize=10')).items.some(x=>x.id===r1.id))
assert.ok(!(await other.call(requestsPath+term)).some(x=>x.id===r1.id))
assert.ok(!(await otherLecturer.call(requestsPath+term)).some(x=>x.id===r1.id))
await other.call(requestsPath+'/'+r1.id+'/decide','POST',{action:'CANCEL',reason:'Sai khoa'},403)
await staff.call(requestsPath+'/'+r1.id+'/decide','POST',{action:'RESCHEDULE',reason:'Sai loại'},400)
await staff.call(requestsPath+'/'+r1.id+'/decide','POST',{action:'RETURNED',reason:'Chưa đủ căn cứ'},204)
assert.equal((await lecturer.call(requestsPath+term)).find(x=>x.id===r1.id).status,'RETURNED')
assert.equal((await student.call(personal)).find(x=>x.id===requestTarget.id).status,'PLANNED')
const r2=await lecturer.call('/class-sessions/'+requestTarget.id+'/requests','POST',requestBody,201)
await staff.call(requestsPath+'/'+r2.id+'/decide','POST',{action:'CANCEL',reason:'Duyệt nghỉ'},204)
assert.equal((await lecturer.call(requestsPath+term)).find(x=>x.id===r2.id).status,'APPROVED')
for(const client of [student,lecturer]) {
 const s=(await client.call(personal)).find(x=>x.id===requestTarget.id)
 assert.equal(s.status,'CANCELLED');assert.equal(s.exception_reason,'Duyệt nghỉ')
}
await staff.call(requestsPath+'/'+r2.id+'/decide','POST',{action:'CANCEL',reason:'Trùng'},409)
const roomTarget=originalSessions[1]
const alternativeRoom=catalog.rooms.find(r=>r.type==='COMPUTER_LAB'&&r.id!==roomTarget.room_id&&r.capacity>=40)
assert.ok(alternativeRoom)
await staff.call('/class-sessions/'+roomTarget.id,'PATCH',{action:'ROOM_CHANGE',roomId:roomTarget.room_id,reason:'Không đổi'},400)
const directRequest=await lecturer.call('/class-sessions/'+roomTarget.id+'/requests','POST',requestBody,201)
const changeKey=randomUUID()
const changeBody={action:'ROOM_CHANGE',roomId:alternativeRoom.id,reason:'Đổi phòng kiểm thử'}
const moved=await staff.call('/class-sessions/'+roomTarget.id,'PATCH',changeBody,200,changeKey)
assert.deepEqual(await staff.call('/class-sessions/'+roomTarget.id,'PATCH',changeBody,200,changeKey),moved)
assert.equal((await lecturer.call(requestsPath+term)).find(x=>x.id===directRequest.id).status,'RETURNED')
for(const client of [student,lecturer]){
 const rows=await client.call(personal)
 assert.equal(rows.find(x=>x.id===roomTarget.id).status,'CANCELLED')
 const replacement=rows.find(x=>x.id===moved.replacementId)
 assert.equal(replacement.room_id,alternativeRoom.id)
 assert.equal(replacement.source_session_id,roomTarget.id)
 assert.equal(replacement.start_at,roomTarget.start_at)
}
const makeup=originalSessions[2]
await staff.call('/class-sessions','POST',{sourceSessionId:makeup.id,date:'2027-01-01',periodFrom:1,roomId:makeup.room_id,reason:'Ngoài kỳ'},400)
const date='2026-09-06'
const makeupBody={sourceSessionId:makeup.id,date,periodFrom:1,roomId:makeup.room_id,reason:'Học bù kiểm thử'}
const rescheduled=await staff.call('/class-sessions','POST',makeupBody,201)
for(const client of [student,lecturer]){
 const rows=await client.call(personal)
 assert.equal(rows.find(x=>x.id===makeup.id).status,'CANCELLED')
 const replacement=rows.find(x=>x.id===rescheduled.replacementId)
 assert.ok(replacement.start_at.startsWith(date));assert.equal(replacement.source_session_id,makeup.id)
}
await staff.call('/class-sessions/'+makeup.id+'/exceptions','POST',{action:'CANCEL',reason:'Trùng ngoại lệ'},409)
const cancelDirect=originalSessions[3]
const pendingDirect=await lecturer.call('/class-sessions/'+cancelDirect.id+'/requests','POST',requestBody,201)
const direct=await staff.call('/class-sessions/'+cancelDirect.id+'/exceptions','POST',{action:'CANCEL',reason:'Nghỉ trực tiếp'})
assert.equal(direct.replacementId,null)
assert.equal((await lecturer.call(requestsPath+term)).find(x=>x.id===pendingDirect.id).status,'APPROVED')
assert.ok((await student.call('/notifications')).some(x=>x.message.includes('Học bù kiểm thử')))
assert.ok((await lecturer.call('/notifications')).some(x=>x.message.includes('Duyệt nghỉ')))
const afterSchedule=await manager.call('/schedule'+term+'&view=all')
const afterStats=await manager.call('/schedule/statistics'+term)
assert.equal(afterStats.rooms.reduce((sum,x)=>sum+x.sessions,0),afterSchedule.filter(x=>x.status!=='CANCELLED').length)
console.log('PASS: lecturer availability rollback, change request scope, return/approve, cancellation, room change, makeup, replay and synchronized schedules')

const chat=(client,message,extra={},key)=>client.call('/chat/messages','POST',{message,semesterId:sem.id,...extra},201,key)
const proposal=(reply)=>reply.exchange.reply.proposal
const decideChat=(client,id,action='confirm',expected=200)=>client.call('/chat/proposals/'+id+'/'+action,'POST',{},expected)
assert.equal((await staff.call('/chat/status')).gemini,false)
assert.equal((await staff.call('/schedule-assistant')).enabled,false)
await staff.call('/schedule-assistant/proposals','POST',{message:'Chạy xếp lịch',semesterId:sem.id},503)
const draftStart=await chat(staff,'Tạo lớp học phần')
assert.ok(draftStart.exchange.reply.draft.subjects.some(x=>x.code==='CSDL'))
assert.ok(draftStart.exchange.reply.draft.subjects.every(x=>x.code!=='KTVM'))
const chatForm={...form,code:'QA.CHAT.DRAFT'}
await student.call('/chat/messages','POST',{message:'Tạo lớp',semesterId:sem.id,draft:chatForm},403)
await other.call('/chat/messages','POST',{message:'Tạo lớp',semesterId:sem.id,draft:chatForm},403)
const studentConversation=await chat(student,'Tạo lớp học phần')
assert.equal(studentConversation.exchange.reply.intent,'DENIED')
assert.match(studentConversation.exchange.created_at,/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z$/)
const studentHistory=await student.call('/chat/conversations/'+studentConversation.conversationId)
assert.equal(studentHistory.exchanges[0].created_at,studentConversation.exchange.created_at)
assert.ok((await student.call('/chat/conversations')).some(x=>x.id===studentConversation.conversationId))
assert.ok(!(await staff.call('/chat/conversations')).some(x=>x.id===studentConversation.conversationId))
assert.equal((await chat(manager,'Hướng dẫn tạo lớp học phần')).exchange.reply.intent,'GUIDE')
await student.call('/chat/conversations/'+draftStart.conversationId,'GET',undefined,404)
await student.call('/chat/messages','POST',{message:'Tiếp tục',semesterId:sem.id,conversationId:draftStart.conversationId},404)
const abandoned=proposal(await chat(staff,'Xem trước lớp nháp',{draft:{...chatForm,code:'QA.CHAT.CANCEL'}}))
await decideChat(manager,abandoned.id,'confirm',403)
await decideChat(staff,abandoned.id,'cancel')
await decideChat(staff,abandoned.id,'confirm',409)
assert.ok(!(await staff.call(list)).some(x=>x.code==='QA.CHAT.CANCEL'))
const msgKey=randomUUID(),draftExtra={draft:chatForm,conversationId:draftStart.conversationId}
const draftPreview=await chat(staff,'Xem trước lớp nháp',draftExtra,msgKey)
assert.deepEqual(await chat(staff,'Xem trước lớp nháp',draftExtra,msgKey),draftPreview)
const draftProposal=proposal(draftPreview)
assert.equal(draftProposal.action,'DRAFT')
assert.ok(Date.parse(draftProposal.expires_at)>Date.now())
assert.ok(!(await staff.call(list)).some(x=>x.code===chatForm.code))
const [saved,replayed]=await Promise.all([decideChat(staff,draftProposal.id),decideChat(staff,draftProposal.id)])
assert.deepEqual(saved,replayed)
assert.equal(saved.action,'DRAFT')
assert.equal((await staff.call(list)).filter(x=>x.code===chatForm.code).length,1)
const history=await staff.call('/chat/conversations/'+draftStart.conversationId)
assert.equal(history.exchanges.length,2)
assert.equal(history.exchanges.at(-1).reply.proposal.outcome,'CONFIRMED')
assert.ok((await staff.call('/chat/conversations?q='+encodeURIComponent('lớp học phần'))).some(x=>x.id===history.id))
assert.equal((await chat(other,'Tra lớp học phần mã QA.CHAT.DRAFT')).exchange.reply.total,0)
assert.equal((await chat(staff,'Tra lớp học phần mã QA.CHAT.DRAFT')).exchange.reply.total,1)
const conflicting=proposal(await chat(staff,'Xem trước lớp nháp',{draft:{...chatForm,code:'QA.CHAT.STALE'}}))
const independent=await staff.call('/course-sections','POST',{...chatForm,code:'QA.CHAT.STALE'},201)
await decideChat(staff,conflicting.id,'confirm',409)
await staff.call('/course-sections/'+independent.id+'/cancel?version=0','POST',{},204)
await staff.call('/course-sections/'+saved.id+'/assignments','PUT',{staffId:teacher.id},204)
const ga=proposal(await chat(staff,'Chạy xếp lịch tự động',{parameters:params}))
assert.equal(ga.action,'GENERATE')
const gaResult=await decideChat(staff,ga.id)
let gaRun
for(let i=0;i<180;i++){
  gaRun=await staff.call('/schedule-runs/'+gaResult.id)
  if(['COMPLETED','FAILED'].includes(gaRun.status))break
  await new Promise(resolve=>setTimeout(resolve,500))
}
assert.equal(gaRun.status,'COMPLETED',JSON.stringify(gaRun))
assert.equal(gaRun.hard_violations,0)
const applyProposal=proposal(await chat(staff,'Áp dụng phương án #'+gaResult.id))
assert.equal(applyProposal.action,'APPLY')
await decideChat(other,applyProposal.id,'confirm',403)
const gaApplied=await decideChat(staff,applyProposal.id)
assert.equal(gaApplied.status,'APPLIED')
assert.equal((await staff.call(list)).find(x=>x.id===saved.id).scheduled,1)
assert.equal((await chat(lecturer,'Thời gian bận')).exchange.reply.target,'availability')
assert.equal((await chat(manager,'Thống kê sử dụng phòng')).exchange.reply.target,'statistics')
assert.equal((await chat(lecturer,'Đề nghị đổi lịch')).exchange.reply.target,'requests')
assert.equal((await chat(manager,'Hồ sơ chờ duyệt')).exchange.reply.target,'approvals')
const scheduleChat=await chat(student,'Lịch học 06/09/2026')
assert.equal(scheduleChat.exchange.reply.intent,'SCHEDULE')
assert.ok(scheduleChat.exchange.reply.items.every(x=>/CSDL.01|KTPM.01/.test(x.detail)))
const nextChat=await chat(student,'Còn ngày mai',{conversationId:scheduleChat.conversationId})
assert.equal(nextChat.exchange.reply.intent,'SCHEDULE')
const readProposal=proposal(await chat(student,'Đánh dấu tất cả thông báo đã đọc'))
assert.equal(readProposal.action,'READ_NOTICES')
assert.ok(readProposal.preview.count>0)
await decideChat(lecturer,readProposal.id,'confirm',403)
const marked=await decideChat(student,readProposal.id)
assert.equal(marked.marked,readProposal.preview.count)
assert.ok((await student.call('/notifications')).every(x=>x.read_at))
assert.equal((await chat(student,'Đánh dấu tất cả thông báo đã đọc')).exchange.reply.proposal,null)
console.log('PASS: HUCEChat intent, conversation isolation, draft preview, confirmed actions, duplicate replay, scope, GA and notice workflow')
