package com.jiyu.agent

import ai.nubi.secure.SignalSession
import ai.nubi.secure.Device
import android.content.Context
import android.util.AtomicFile
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URI
import java.net.URL
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONArray.rows() = List(length()) { getJSONObject(it) }
internal fun ByteArray.b64(): String = Base64.getEncoder().encodeToString(this)
internal fun String.bytes64(): ByteArray = Base64.getDecoder().decode(this)
internal fun uuid() = UUID.randomUUID().toString()

/** All disk transactions run on the host's serial dispatcher. No plaintext fallback. */
internal class Session(context: Context, private val safety: ai.decisionos.nubi.ui.compose.NubiSafety) {
    private val file = AtomicFile(context.noBackupFilesDir.resolve("signal-v3"))
    private val key = Device.key()
    private val aad = "jiyu-signal-v3".toByteArray()
    @Volatile var data: JSONObject = if (file.baseFile.exists() || context.noBackupFilesDir.resolve("signal-v3.bak").exists()) {
        val raw = file.readFully()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128,raw,0,12))
        cipher.updateAAD(aad)
        JSONObject(String(cipher.doFinal(raw,12,raw.size-12), Charsets.UTF_8))
    } else JSONObject()
        private set

    init {
        if (data.length()==0) commit(JSONObject().put("signal",SignalSession.create()))
    }
    val card = SignalSession.card(data.getJSONObject("signal"))
    val me = SignalSession.id(card)

    // A pinned, ordered roster allocates a distinct one-time bundle per sender.
    private fun slot(roster: List<String>, owner: String, user: String): Int =
        (roster.filterNot { it==owner }.indexOf(user)+1).also { require(it in 1..SignalSession.SLOTS) }

    private fun exchange(next:JSONObject, member:JSONObject, input:ByteArray, outgoing:Boolean):ByteArray {
        val ids=peers.map { it.getString("pin") }
        val peer=member.getString("pin")
        return SignalSession.exchange(next.getJSONObject("signal"),member.getString("card").bytes64(),
            slot(ids,me,peer),slot(ids,peer,me),input,outgoing)
    }

    private fun commit(next: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key)
        cipher.updateAAD(aad)
        val raw = cipher.iv + cipher.doFinal(next.toString().toByteArray())
        val stream = file.startWrite()
        try {
            stream.write(raw)
            file.finishWrite(stream)
            data = next
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }
    val paired get() = data.has("profile")
    val profile get() = data.getJSONObject("profile")
    val peers get() = profile.getJSONArray("members").rows()
    val agent get() = profile.getString("agent")
    val room get() = profile.getString("room")
    val posts get() = data.getJSONArray("posts").rows()

    // Invitations are accepted only from the fixed operator service. No private keys leave the handset.
    private fun redeem(invite: JSONObject): JSONObject {
        val base="https://nubi-i.ryul-lab.com/jiyu/access"
        require(invite.getInt("invite")==1 && invite.getString("url")==base)
        val token=invite.getString("access")
        require(token.matches(Regex("[0-9a-f]{64}")))
        val conn=URL("$base/enroll").openConnection(Proxy.NO_PROXY) as javax.net.ssl.HttpsURLConnection
        try {
            conn.instanceFollowRedirects=false
            conn.useCaches=false
            conn.connectTimeout=6000
            conn.readTimeout=25000
            conn.requestMethod="POST"
            conn.setRequestProperty("Authorization","Bearer "+token)
            conn.setRequestProperty("Content-Type","application/octet-stream")
            conn.doOutput=true
            conn.setFixedLengthStreamingMode(card.size)
            conn.outputStream.use { it.write(card) }
            check(conn.responseCode==200)
            val profile=JSONObject(String(readBounded(conn,1048576),Charsets.UTF_8))
            require(profile.getString("url")=="$base/$me")
            return profile
        } finally { conn.disconnect() }
    }
    private fun readBounded(conn:HttpURLConnection,limit:Int):ByteArray {
        require(conn.contentLengthLong in -1L..limit.toLong())
        return conn.inputStream.use { input ->
            val out=java.io.ByteArrayOutputStream()
            val buf=ByteArray(8192)
            while(true) {
                val n=input.read(buf)
                if(n<0) break
                require(out.size()+n<=limit)
                out.write(buf,0,n)
            }
            out.toByteArray()
        }
    }
    fun enroll(raw: ByteArray) {
        check(!paired && raw.size <= 1024*1024)
        val config = JSONObject(String(raw,Charsets.UTF_8))
        val p = if(config.has("invite")) { check(safety.accepted); redeem(config) } else config
        val url = URI(p.getString("url"))
        require(url.rawUserInfo==null && url.host!=null && url.rawFragment==null && url.rawQuery==null)
        require(url.scheme=="https" || (BuildConfig.DEBUG && url.scheme=="http" && url.host=="127.0.0.1"))
        require(p.getInt("v")==3 && p.getString("me")==me && p.getString("agent")!=me)
        require(p.getString("token").matches(Regex("[0-9a-f]{64}")))
        UUID.fromString(p.getString("room"))
        val members = p.getJSONArray("members").rows()
        require(members.size in 2..17)
        val ids = members.map {
            val pub = it.getString("card").bytes64()
            require(SignalSession.id(pub)==it.getString("pin"))
            require(it.getString("name").length in 1..24)
            it.getString("pin")
        }
        require(ids.distinct().size==ids.size && me in ids && p.getString("agent") in ids)
        val identities=members.map {
            val pin=it.getString("pin")
            val publicCard=it.getString("card").bytes64()
            if (pin!=me) SignalSession.validate(publicCard,slot(ids,pin,me))
            JSONObject(String(publicCard,Charsets.UTF_8)).getString("identity")
        }
        require(identities.distinct().size==members.size)
        commit(JSONObject(data.toString()).put("profile",p).put("queue",JSONObject()).put("posts",JSONArray()).put("seen",JSONObject()))
    }

    // The original envelope is persisted before any network action, including group fan-out.
    fun submit(event: JSONObject, post: JSONObject? = null) {
        val next = JSONObject(data.toString())
        check(safety.accepted)
        val chat = event.getString("type")=="chat"
        val targets = peers.filter { val id=it.getString("pin"); if (chat) id!=me && id!=agent && !safety.isBlocked(id) else id==agent }
        require(targets.isNotEmpty())
        val raw = event.put("room",room).put("time",System.currentTimeMillis()).toString().toByteArray()
        targets.forEach {
            val packet=exchange(next,it,raw,true)
            require(packet.size<=262144)
            next.getJSONObject("queue").put(SignalSession.id(packet),packet.b64())
        }
        post?.let {
            val events=next.getJSONArray("posts")
            events.put(it)
            while (events.length()>300) events.remove(0)
        }
        if (event.getString("type")=="task") {
            check(!next.has("active"))
            next.put("active",event.getString("id")).put("group",event.getBoolean("group")).put("seq",0)
        }
        if (event.getString("type")=="resolve") {
            require(next.getString("approval")==event.getString("approval"))
            next.remove("approval")
        }
        commit(next)
    }

    private fun http(method: String, path: String, body: ByteArray?=null): ByteArray {
        val url = URL(profile.getString("url")+"/v3/"+path)
        val c = url.openConnection(Proxy.NO_PROXY) as HttpURLConnection
        try {
            c.instanceFollowRedirects=false
            c.useCaches=false
            c.connectTimeout=4500
            c.readTimeout=8000
            c.requestMethod=method
            c.setRequestProperty("Authorization","Bearer "+profile.getString("token"))
            if (body!=null) {
                c.doOutput=true
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            check(c.responseCode in 200..201)
            return readBounded(c,262144)
        } finally { c.disconnect() }
    }

    fun sync() {
        for (id in data.getJSONObject("queue").keys().asSequence().toList()) {
            val packet=data.getJSONObject("queue").getString(id).bytes64()
            val dest=SignalSession.hex(packet.copyOfRange(36,68))
            check(SignalSession.id(packet)==id)
            if(dest==agent || !safety.isBlocked(dest)) http("PUT","$dest/$id",packet)
            val next=JSONObject(data.toString())
            next.getJSONObject("queue").remove(id)
            commit(next)
        }
        var rejected=false
        for (id in String(http("GET",me),Charsets.US_ASCII).lines().filter(String::isNotBlank)) {
            require(id.matches(Regex("[a-f0-9]{64}")))
            if (!data.getJSONObject("seen").has(id)) {
                val raw=http("GET","$me/$id")
                require(SignalSession.id(raw)==id)
                // A malformed peer envelope cannot starve the entire mailbox.
                try { accept(id, raw) }
                catch (_: SecurityException) { rejected=true }
                catch (_: IllegalArgumentException) { rejected=true }
                catch (_: org.json.JSONException) { rejected=true }
            }
            http("DELETE","$me/$id")
        }
        if (rejected) throw SecurityException("rejected envelope")
    }

    private fun accept(id: String, raw: ByteArray) {
        require(raw.size>68)
        val sender=SignalSession.hex(raw.copyOfRange(4,36))
        val member=requireNotNull(peers.singleOrNull { it.getString("pin")==sender })
        val next=JSONObject(data.toString())
        val clear=try { exchange(next,member,raw,false) }
            catch (e:Exception) { throw SecurityException("Signal message rejected",e) }
        val msg=JSONObject(String(clear,Charsets.UTF_8))
        require(msg.getString("room")==room && sender!=me)
        val events=next.getJSONArray("posts")
        val text=msg.getString("text")
        require(text.length in 1..16000)
        if (sender==agent) {
            require(msg.getString("type")=="status")
            if (msg.getString("request")==data.optString("active") && data.has("active") && msg.getInt("seq")>data.optInt("seq")) {
                val status=msg.getString("state")
                next.put("seq",msg.getInt("seq"))
                next.remove("approval")
                if (status=="awaiting_approval") next.put("approval",msg.getString("approval"))
                if (status in setOf("completed","cancelled","failed","unknown")) next.remove("active")
                events.put(msg.put("group",data.getBoolean("group")).put("author",sender).put("id",id))
            }
        } else {
            require(msg.getString("type")=="chat")
            if (!safety.isBlocked(sender)) events.put(JSONObject().put("id",id).put("author",sender).put("text",text).put("group",true))
        }
        next.getJSONObject("seen").put(id,true)
        while (events.length()>300) events.remove(0)
        commit(next)
    }
}
