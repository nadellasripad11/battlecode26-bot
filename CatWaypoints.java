import battlecode.world.*;
import java.io.*;
import java.util.*;

/**
 * CatWaypoints — dump a map's cat waypoints (engine data, not a guess).
 * Usage: java CatWaypoints <map.map26> [more...]
 * Prints each cat's waypoint list as map locations (index -> x,y via width).
 */
public class CatWaypoints {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.err.println("usage: CatWaypoints <map.map26> [more...]"); System.exit(2); }
        for (String path : args) {
            LiveMap m = GameMapIO.loadMap(new FileInputStream(path), false);
            System.out.println("map=" + m.getMapName() + " W=" + m.getWidth() + " H=" + m.getHeight()
                + " origin=" + m.getOrigin() + " cats=" + m.getNumCats());
            ArrayList<int[]> wps = m.getCatWaypoints();
            ArrayList<Integer> ids = m.getCatWaypointIDs();
            for (int c = 0; c < wps.size(); c++) {
                int[] wp = wps.get(c);
                StringBuilder sb = new StringBuilder();
                sb.append("  cat#").append(c).append(" id=").append(ids.get(c)).append(" waypoints:");
                for (int idx : wp) {
                    int x = idx % m.getWidth() + m.getOrigin().x;
                    int y = idx / m.getWidth() + m.getOrigin().y;
                    sb.append(" (").append(x).append(",").append(y).append(")");
                }
                System.out.println(sb);
            }
        }
    }
}
