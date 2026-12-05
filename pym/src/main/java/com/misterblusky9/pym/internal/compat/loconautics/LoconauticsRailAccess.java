package com.misterblusky9.pym.internal.compat.loconautics;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

public interface LoconauticsRailAccess {
    double pym$leadingScale();

    double pym$trailingScale();

    ServerSubLevel pym$leadingHost();

    ServerSubLevel pym$trailingHost();

    boolean pym$hasBothEdges();
}
