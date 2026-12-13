<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="concat-0-0">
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
                <string>let:xs = userseq:[UserTypeIntBool(1,true), UserTypeIntBool(2,false)]</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:ys = userseq:[UserTypePoly(&quot;p&quot;,5,6), UserTypeIntBool(2,false), UserTypeIntBool(1,true)]</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:p = UserTypePoly(&quot;p&quot;,5,6)</string>
            </attr>
        </edge>
    </graph>
</gxl>
