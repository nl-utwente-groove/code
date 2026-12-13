<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="construct-0-0">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="c">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <edge from="c" to="c">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:xs = [1, 2, 3]</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:ys = [3, 4]</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:q = UserTypePoly("q",1,2,3)</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:s = UserTypeSeqPair([1, 2, 3],3,4)</string>
            </attr>
        </edge>
    </graph>
</gxl>
