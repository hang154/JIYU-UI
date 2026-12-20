package ai.nubi.secure;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;
import org.json.JSONObject;
import org.signal.libsignal.protocol.*;
import org.signal.libsignal.protocol.ecc.*;
import org.signal.libsignal.protocol.kem.*;
import org.signal.libsignal.protocol.message.*;
import org.signal.libsignal.protocol.state.*;
import org.signal.libsignal.protocol.state.impl.InMemorySignalProtocolStore;
import org.signal.libsignal.protocol.util.KeyHelper;

/**
 * Local persistence adapter for libsignal. Pass a private transaction snapshot.
 * Commit the updated snapshot and the inbox/outbox together, only after success.
 */
public final class SignalSession {
    public static final int SLOTS = 16;
    private static final int DEVICE = 1;
    private static final int SIGNED = 1;
    private SignalSession() {}
    public static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
    public static byte[] decode(String s) { return Base64.getDecoder().decode(s); }
    static byte[] bytes(JSONObject o, String k) throws Exception { return decode(o.getString(k)); }
    public static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x:b) s.append(Character.forDigit((x&255)>>>4,16)).append(Character.forDigit(x&15,16));
        return s.toString();
    }
    private static byte[] hash(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }
    public static String id(byte[] data) throws Exception { return hex(hash(data)); }
    private static void check(boolean condition) {
        if (!condition) throw new SecurityException("Invalid Signal registration or message");
    }

    public static JSONObject create() throws Exception {
        IdentityKeyPair identity = IdentityKeyPair.generate();
        ECKeyPair ec = ECKeyPair.generate();
        long now = System.currentTimeMillis();
        SignedPreKeyRecord signed = new SignedPreKeyRecord(SIGNED,now,ec,
            identity.getPrivateKey().calculateSignature(ec.getPublicKey().serialize()));
        JSONObject pub = new JSONObject().put("version",3).put("aci",UUID.randomUUID().toString())
            .put("reg",KeyHelper.generateRegistrationId(false))
            .put("identity",b64(identity.getPublicKey().serialize()))
            .put("signed",b64(ec.getPublicKey().serialize())).put("signature",b64(signed.getSignature()));
        JSONObject oneTime = new JSONObject();
        // A separate one-time EC and Kyber prekey for each other roster position.
        for (int n=1; n<=SLOTS; n++) {
            PreKeyRecord pre = new PreKeyRecord(n,ECKeyPair.generate());
            KEMKeyPair pair = KEMKeyPair.generate(KEMKeyType.KYBER_1024);
            byte[] pq = pair.getPublicKey().serialize();
            KyberPreKeyRecord kyber = new KyberPreKeyRecord(n,now,pair,
                identity.getPrivateKey().calculateSignature(pq));
            pub.put("p"+n,new JSONObject().put("ec",b64(pre.getKeyPair().getPublicKey().serialize()))
                .put("pq",b64(pq)).put("sig",b64(kyber.getSignature())));
            oneTime.put("p"+n,new JSONObject().put("ec",b64(pre.serialize())).put("pq",b64(kyber.serialize())));
        }
        return new JSONObject().put("idKey",b64(identity.serialize())).put("spk",b64(signed.serialize()))
            .put("keys",oneTime).put("sessions",new JSONObject())
            .put("card",b64(pub.toString().getBytes(StandardCharsets.UTF_8)));
    }

    public static byte[] card(JSONObject state) throws Exception { return bytes(state,"card"); }
    private static SignalProtocolAddress address(JSONObject card) throws Exception {
        return new SignalProtocolAddress(UUID.fromString(card.getString("aci")).toString(), DEVICE);
    }
    static PreKeyBundle bundle(JSONObject pub, int slot) throws Exception {
        check(pub.getInt("version")==3 && slot>=1 && slot<=SLOTS);
        JSONObject keys = pub.getJSONObject("p"+slot);
        return new PreKeyBundle(pub.getInt("reg"), DEVICE, slot,new ECPublicKey(bytes(keys,"ec")),
            SIGNED,new ECPublicKey(bytes(pub,"signed")),bytes(pub,"signature"),
            new IdentityKey(bytes(pub,"identity")),slot,new KEMPublicKey(bytes(keys,"pq")),bytes(keys,"sig"));
    }
    public static void validate(byte[] remote, int slot) throws Exception {
        JSONObject pub = new JSONObject(new String(remote, StandardCharsets.UTF_8));
        address(pub);
        PreKeyBundle b = bundle(pub,slot);
        ECPublicKey identity = b.getIdentityKey().getPublicKey();
        check(identity.verifySignature(b.getSignedPreKey().serialize(),b.getSignedPreKeySignature()));
        check(identity.verifySignature(b.getKyberPreKey().serialize(),b.getKyberPreKeySignature()));
    }

    // First 68 bytes are relay routing metadata only: official message type and device IDs.
    // The remaining bytes are exactly CiphertextMessage.serialize().
    public static byte[] exchange(JSONObject tx,byte[] peer,int localSlot,int remoteSlot,
                                  byte[] input,boolean outgoing) throws Exception {
        check(localSlot>=1 && localSlot<=SLOTS && remoteSlot>=1 && remoteSlot<=SLOTS);
        byte[] own = card(tx);
        JSONObject remote = new JSONObject(new String(peer, StandardCharsets.UTF_8));
        JSONObject local = new JSONObject(new String(own, StandardCharsets.UTF_8));
        SignalProtocolAddress src=address(local), dst=address(remote);
        check(!src.equals(dst) && !local.getString("identity").equals(remote.getString("identity")));
        InMemorySignalProtocolStore store = new InMemorySignalProtocolStore(
            new IdentityKeyPair(bytes(tx,"idKey")),local.getInt("reg"));
        IdentityKey expected = new IdentityKey(bytes(remote,"identity"));
        store.saveIdentity(dst,expected);
        JSONObject sessions=tx.getJSONObject("sessions");
        String pin=id(peer);
        if (sessions.has(pin)) store.storeSession(dst,new SessionRecord(bytes(sessions,pin)));
        SessionCipher cipher = new SessionCipher(store,src,dst);
        byte[] result;
        if (outgoing) {
            if (!sessions.has(pin)) new SessionBuilder(store,dst,src).process(bundle(remote,remoteSlot));
            CiphertextMessage encrypted=cipher.encrypt(input);
            byte[] body=encrypted.serialize();
            result=ByteBuffer.allocate(68+body.length).putInt(encrypted.getType())
                .put(hash(own)).put(hash(peer)).put(body).array();
        } else {
            check(input.length>68 && Arrays.equals(hash(peer),Arrays.copyOfRange(input,4,36))
                && Arrays.equals(hash(own),Arrays.copyOfRange(input,36,68)));
            int type=ByteBuffer.wrap(input).getInt();
            byte[] msg=Arrays.copyOfRange(input,68,input.length);
            if (type==CiphertextMessage.PREKEY_TYPE) {
                PreKeySignalMessage pre=new PreKeySignalMessage(msg);
                check(expected.equals(pre.getIdentityKey()) && pre.getRegistrationId()==remote.getInt("reg")
                    && pre.getPreKeyId().orElse(-1)==localSlot);
                JSONObject keys=tx.getJSONObject("keys");
                String index="p"+localSlot;
                if (keys.has(index)) {
                    JSONObject pair=keys.getJSONObject(index);
                    store.storeSignedPreKey(SIGNED,new SignedPreKeyRecord(bytes(tx,"spk")));
                    store.storePreKey(localSlot,new PreKeyRecord(bytes(pair,"ec")));
                    store.storeKyberPreKey(localSlot,new KyberPreKeyRecord(bytes(pair,"pq")));
                }
                result=cipher.decrypt(pre);
                if (store.hasKyberPreKeyBeenUsed(localSlot)) {
                    check(!store.containsPreKey(localSlot));
                    keys.remove(index);
                }
            } else {
                check(type==CiphertextMessage.WHISPER_TYPE && sessions.has(pin));
                result=cipher.decrypt(new SignalMessage(msg));
            }
        }
        SessionRecord current=store.loadSession(dst);
        check(expected.equals(current.getRemoteIdentityKey()) && current.getRemoteRegistrationId()==remote.getInt("reg"));
        sessions.put(pin,b64(current.serialize()));
        return result;
    }
}
