<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="pick-0-1">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="c">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <node id="d">
            <attr name="layout">
                <string>300 80 60 30</string>
            </attr>
        </node>
        <edge from="c" to="c">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:xs = userseq:[UserTypeIntBool(1,true), UserTypePoly(&quot;p&quot;,5,6)]</string>
            </attr>
        </edge>
        <edge from="d" to="d">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="d" to="d">
            <attr name="label">
                <string>let:p = UserTypePoly(&quot;p&quot;,5,6)</string>
            </attr>
        </edge>
    </graph>
</gxl>
