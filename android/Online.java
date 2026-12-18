package ir.deathamir.hokm;

import java.net.*;
import java.io.*;
import java.util.*;
import org.json.*;

final class Online {
    static JSONObject send(String base,JSONObject data)throws Exception{
        URL url=URI.create(base+"/api").toURL();
        if(!url.getProtocol().equals("https"))throw new IOException();
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        try{
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setDoOutput(true);
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type","application/json");
            try(OutputStream stream=c.getOutputStream()){stream.write(data.toString().getBytes("UTF-8"));}
            if(c.getResponseCode()==400)throw new IllegalArgumentException();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                StringBuilder body=new StringBuilder();
                String line;
                while((line=r.readLine())!=null)body.append(line);
                return new JSONObject(body.toString());
            }
        }finally{c.disconnect();}
    }
    static void cards(JSONArray a,List<Integer> list)throws Exception{
        for(int i=0;i<a.length();i++)list.add(a.getInt(i));
    }
    static void pile(JSONArray a,List<int[]> list)throws Exception{
        for(int i=0;i<a.length();i++)list.add(new int[]{a.getJSONArray(i).getInt(0),a.getJSONArray(i).getInt(1)});
    }
    static Match parse(JSONObject o)throws Exception{
        if(!o.has("room"))return null;
        Match m=new Match();
        m.room=o.getString("room");
        m.host=o.getBoolean("host");
        m.chip=o.getInt("chip");
        m.me=o.getInt("me");
        m.king=o.getInt("king");
        m.waiting=!o.has("hand");
        JSONArray users=o.getJSONArray("players");
        for(int i=0;i<4;i++){
            JSONArray p=users.optJSONArray(i);
            m.names[i]=p==null?"…":p.getString(0);
            m.faces[i]=p==null?-1:p.getInt(1)-1;
        }
        if(m.waiting)return m;
        m.turn=o.getInt("turn");
        m.step=o.optInt("step");
        m.trump=o.optInt("trump",-1);
        m.win=o.optInt("win",-1);
        for(int i=0;i<2;i++){
            m.score[i]=o.getJSONArray("score").getInt(i);
            m.tricks[i]=o.getJSONArray("tricks").getInt(i);
        }
        cards(o.getJSONArray("hand"),m.hand);
        cards(o.getJSONArray("allowed"),m.allowed);
        pile(o.getJSONArray("pile"),m.pile);
        pile(o.getJSONArray("last"),m.last);
        return m;
    }
}
