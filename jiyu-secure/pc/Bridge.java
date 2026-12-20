package ai.nubi.secure;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Stateless JVM bridge. Private snapshots travel only on anonymous process pipes. */
public final class Bridge {
    public static void main(String[] args) throws Exception {
        JSONObject q=new JSONObject(new String(System.in.readAllBytes(),StandardCharsets.UTF_8));
        JSONObject tx=q.has("state") ? q.getJSONObject("state") : SignalSession.create();
        byte[] result=SignalSession.card(tx);
        switch(args[0]) {
            case "card": break;
            case "pair":
                SignalSession.validate(SignalSession.bytes(q,"peer"),q.getInt("remote"));
                break;
            case "send": case "receive":
                result=SignalSession.exchange(tx,SignalSession.bytes(q,"peer"),q.getInt("local"),
                    q.getInt("remote"),SignalSession.bytes(q,"data"),args[0].equals("send"));
                break;
            default: throw new IllegalArgumentException();
        }
        System.out.print(new JSONObject().put("state",tx).put("result",SignalSession.b64(result)));
    }
}
