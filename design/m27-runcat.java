    /** CAT (M27): seek the cat to bite/trap it — the BRCatMicro port.
     * Entry is StateUpdater (r>=300, cat sensed, no enemy within 25,
     * not carrying). Attack an adjacent cat first, then close with the
     * cat via the cat-micro cascade (Micro.doCatMicroMove) when near,
     * or Nav.goTo when far. */
    static void runCat() throws GameActionException {
        if (G.nearestCat == null) { G.state = G.EXPLORE; return; }
        // Bite an adjacent cat first — this IS the damage.
        if (G.rc.isActionReady()) {
            for (RobotInfo c : G.sensedCats) {
                if (G.rc.canAttack(c.location)) { G.rc.attack(c.location); break; }
            }
        }
        // Cat trap toward the cat (coop only) when close and rich.
        if (G.rc.isActionReady() && G.rc.isCooperation() && G.rc.getGlobalCheese() > 150 &&
            G.nearestCatDist <= 64 && G.rc.getNumberCatTraps() < 10) {
            MapLocation cat = G.nearestCat.location;
            MapLocation toward = G.myLoc.add(G.myLoc.directionTo(cat));
            if (G.rc.canPlaceCatTrap(toward)) G.rc.placeCatTrap(toward);
        }
        if (G.nearestCatDist > 16) {
            Nav.goTo(G.nearestCat.location);
        } else if (G.rc.isMovementReady()) {
            Micro.doCatMicroMove();
        }
        // After moving, bite again if a cat is now adjacent (no-op if
        // the action is already spent — mirrors GST's attack-move-attack).
        if (G.rc.isActionReady()) {
            for (RobotInfo c : G.sensedCats) {
                if (G.rc.canAttack(c.location)) { G.rc.attack(c.location); break; }
            }
        }
    }
