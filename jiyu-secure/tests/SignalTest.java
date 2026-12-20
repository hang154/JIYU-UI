package ai.nubi.secure;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
import org.json.JSONObject;
import org.signal.libsignal.protocol.message.*;
import static ai.nubi.secure.SignalSession.*;

public final class SignalTest {
    private static final byte[] prompt="Local verification message 20261221".getBytes(StandardCharsets.UTF_8);
    static byte[] send(JSONObject a,JSONObject b) throws Exception {
        return exchange(a,card(b),1,1,prompt,true);
    }
    static void read(JSONObject b,JSONObject a,byte[] m) throws Exception {
        assert Arrays.equals(prompt,exchange(b,card(a),1,1,m,false));
    }
    static void reject(JSONObject b,JSONObject a,byte[] m) {
        try { read(new JSONObject(b.toString()),a,m); }
        catch (Exception e) { return; }
        throw new AssertionError("Accepted invalid message");
    }
    static int inspect(byte[] packet) throws Exception {
        int type=ByteBuffer.wrap(packet).getInt();
        byte[] body=Arrays.copyOfRange(packet,68,packet.length);
        SignalMessage msg;
        if(type==CiphertextMessage.PREKEY_TYPE) {
            PreKeySignalMessage wrapped=new PreKeySignalMessage(body);
            assert wrapped.getPreKeyId().isPresent();
            msg=wrapped.getWhisperMessage();
        } else {
            assert type==CiphertextMessage.WHISPER_TYPE;
            msg=new SignalMessage(body);
        }
        int size=msg.getPqRatchet().length;
        System.out.printf("libsignal packet type=%d version=%d pq_ratchet_bytes=%d%n",type,msg.getMessageVersion(),size);
        assert size>0;
        return type;
    }
    public static void main(String[] args) throws Exception {
        if(args.length>0) {
            for(String path:args) inspect(Files.readAllBytes(Path.of(path)));
            return;
        }
        JSONObject a=create(),b=create(),c=create();
        validate(card(a),1);
        JSONObject bad=new JSONObject(new String(card(a),StandardCharsets.UTF_8));
        bad.getJSONObject("p1").put("sig",b64(new byte[64]));
        try { validate(bad.toString().getBytes(StandardCharsets.UTF_8),1);throw new AssertionError(); }
        catch(SecurityException expected) {}
        byte[] first=send(a,b),second=send(a,b);
        assert inspect(first)==CiphertextMessage.PREKEY_TYPE;
        reject(b,c,first);
        byte[] invalid=first.clone();
        invalid[invalid.length-1]^=1;
        reject(b,a,invalid);
        read(b,a,first);
        assert !b.getJSONObject("keys").has("p1");
        reject(b,a,first);
        b=new JSONObject(b.toString());
        read(b,a,second);
        byte[] reply=send(b,a);
        assert inspect(reply)==CiphertextMessage.WHISPER_TYPE;
        read(a,b,reply);
        a=new JSONObject(a.toString());
        byte[] early=send(a,b),late=send(a,b);
        assert inspect(late)==CiphertextMessage.WHISPER_TYPE;
        read(b,a,late);
        read(b,a,early);
        reject(b,a,early);
        JSONObject d=create();
        byte[] m=send(c,d),n=send(d,c);
        read(c,d,n);
        read(d,c,m);
        read(d,c,send(c,d));
        read(c,d,send(d,c));
        System.out.println("PASS signed PQ prekeys, consumption, ratchet, restart, replay, ordering and simultaneous initiation");
    }
}
