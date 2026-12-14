package com.castro.player;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

final class Catalog {
    static final class Item {
        final String id, name, group, kind, url;
        Item(String id,String name,String group,String kind,String url){this.id=id;this.name=name;this.group=group;this.kind=kind;this.url=url;}
    }
    static String enc(String s) { try { return URLEncoder.encode(s,"UTF-8"); } catch(Exception e){throw new IllegalArgumentException(e);} }
    static String segment(String s){return enc(s).replace("+","%20");}
    static String http(String url) throws Exception { URL u=new URL(url); if(!u.getProtocol().equals("http")&&!u.getProtocol().equals("https"))throw new IOException("Use an HTTP or HTTPS URL."); return url; }
    static String read(InputStream in) throws IOException {
        try(InputStream stream=in;ByteArrayOutputStream out=new ByteArrayOutputStream()) { byte[] buf=new byte[16384];int n;while((n=stream.read(buf))!=-1){if(out.size()+n>64*1024*1024)throw new IOException("Playlist exceeds 64 MB.");out.write(buf,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8); }
    }
    static String fetch(String url) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(http(url)).openConnection(); c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","Castro-Player/1.0");
        try{int status=c.getResponseCode();if(status<200||status>=300)throw new IOException("Provider returned HTTP "+status);return read(c.getInputStream());}finally{c.disconnect();}
    }
    static String attr(String line,String key){Matcher m=Pattern.compile("(?:^|\\s)"+Pattern.quote(key)+"=\"([^\"]*)\"",Pattern.CASE_INSENSITIVE).matcher(line);return m.find()?m.group(1):"";}
    static List<Item> m3u(String text,String base) throws Exception {
        List<Item> items=new ArrayList<>();String name="",group="Uncategorized"; boolean hls=false;
        if(text.contains("#EXT-X-TARGETDURATION")||text.contains("#EXT-X-STREAM-INF")){if(base==null)throw new IOException("Use a URL for a direct HLS stream.");items.add(new Item("m3u:"+base,"HLS stream","Live TV","Live TV",base));return items;}
        for(String raw:text.split("\\r?\\n")){String line=raw.trim().replaceFirst("^\\uFEFF","");if(line.startsWith("#EXTINF:")){boolean quote=false;int comma=-1;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='\"')quote=!quote;else if(ch==','&&!quote){comma=i;break;}} name=comma>=0?line.substring(comma+1).trim():attr(line,"tvg-name");group=attr(line,"group-title");if(group.isEmpty())group="Uncategorized";}
            else if(line.startsWith("#EXTGRP:")){group=line.substring(8).trim();}
            else if(!line.isEmpty()&&!line.startsWith("#")){String u=line;try{if(base!=null)u=new URL(new URL(base),line).toString();http(u);}catch(Exception ignored){continue;}String kind="Live TV";String lower=u.toLowerCase(Locale.ROOT);if(lower.contains("/movie/"))kind="Movies";else if(lower.contains("/series/"))kind="Episodes";items.add(new Item("m3u:"+u,name.isEmpty()?"Stream "+(items.size()+1):name,group,kind,u));name="";group="Uncategorized";}}
        if(items.isEmpty())throw new IOException("No playable HTTP(S) entries found.");return items;
    }
    static final class Xtream {
        final String server,user,pass;
        Xtream(String server,String user,String pass)throws Exception{server=server.trim().replaceAll("/+$","");http(server);URL url=new URL(server);if(url.getUserInfo()!=null||url.getQuery()!=null||url.getRef()!=null)throw new IOException("Enter the server base URL only.");this.server=server;this.user=user;this.pass=pass;}
        String api(String action,String extra)throws Exception{return fetch(server+"/player_api.php?username="+enc(user)+"&password="+enc(pass)+(action.isEmpty()?"":"&action="+action)+extra);}
        void auth()throws Exception{JSONObject info=new JSONObject(api("","")).optJSONObject("user_info");if(info==null||!info.optString("auth").equals("1"))throw new IOException("Login rejected by provider.");if(!info.optString("status","Active").equalsIgnoreCase("Active"))throw new IOException("Subscription is not active.");}
        List<Item> load(String kind)throws Exception{String prefix=kind.equals("Live TV")?"live":kind.equals("Movies")?"vod":"series";Map<String,String> groups=new HashMap<>();try{JSONArray a=new JSONArray(api("get_"+prefix+"_categories",""));for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);groups.put(o.optString("category_id"),o.optString("category_name"));}}catch(Exception ignored){}
            JSONArray a=new JSONArray(api(prefix.equals("series")?"get_series":"get_"+prefix+"_streams",""));List<Item> out=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String id=o.optString(prefix.equals("series")?"series_id":"stream_id");if(id.isEmpty())continue;String group=groups.get(o.optString("category_id"));String url=prefix.equals("series")?"":stream(prefix.equals("vod")?"movie":"live",id,prefix.equals("live")?"m3u8":o.optString("container_extension","mp4"));out.add(new Item(prefix+":"+id,o.optString("name","Untitled"),group==null?"Uncategorized":group,kind,url));}return out;}
        String stream(String type,String id,String ext){if(!ext.matches("[A-Za-z0-9]+"))ext="mp4";return server+"/"+type+"/"+segment(user)+"/"+segment(pass)+"/"+segment(id)+"."+ext;}
        List<Item> episodes(Item item)throws Exception{JSONObject data=new JSONObject(api("get_series_info","&series_id="+enc(item.id.substring(7))));Object episodes=data.opt("episodes");List<Item> out=new ArrayList<>();if(episodes instanceof JSONObject){JSONObject o=(JSONObject)episodes;List<String> keys=new ArrayList<>();Iterator<String> it=o.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys,(a,b)->{try{return Integer.compare(Integer.parseInt(a),Integer.parseInt(b));}catch(Exception e){return a.compareTo(b);}});for(String season:keys){JSONArray rows=o.optJSONArray(season);if(rows!=null)addEpisodes(rows,season,out);}}else if(episodes instanceof JSONArray){JSONArray a=(JSONArray)episodes;for(int i=0;i<a.length();i++){JSONArray rows=a.optJSONArray(i);if(rows!=null)addEpisodes(rows,""+(i+1),out);}}return out;}
        void addEpisodes(JSONArray a,String season,List<Item> out)throws Exception{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String id=o.optString("id");if(!id.isEmpty())out.add(new Item("episode:"+id,"S"+season+" · E"+o.optString("episode_num",String.valueOf(i+1))+" · "+o.optString("title","Episode"),"Season "+season,"Episodes",stream("series",id,o.optString("container_extension","mp4"))));}}
    }
}
