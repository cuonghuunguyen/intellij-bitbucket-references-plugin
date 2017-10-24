// Copyright 2017 Atlassian
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
//     You may obtain a copy of the License at
//
// https://www.apache.org/licenses/LICENSE-2.0
//
//     Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
//     WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//     See the License for the specific language governing permissions and
// limitations under the License.

$(function () {
    AP.require("dialog", function (dialog) {
        $(".kill-dialog").on("click", function () {
            dialog.close();
        });

        if ($("#openfile").length > 0) {
            console.log('Opening file...');

            var img = new Image();
            img.onerror = function() {
                console.log('Jetbrains down?');
                $(".aui-dialog2-content").loadTemplate($("#error"), {}, {});
            };
            img.onload = function () {
                dialog.close();
            };
            img.src = 'http://localhost:23946/bitbucket/file?url=' + qs('file');
        } else if ($('#merge').length > 0) {
            merge();
        }
    });
});

/**
 * Paginates over a Bitbucket Cloud REST endpoint.
 */
var paginate = function(url, visitor, error) {
    AP.require('request', function (request) {
        request({
            url: url,
            success: function(data) {
                for (var i = 0; i < data.values.length; i++) {
                    if (visitor(data.values[i])) {
                        return;
                    }
                }
                if (data.next) {
                    paginate(data.next, visitor, error);
                }
            },
            error: error
        })
    });
};

/**
 * Function to read query parameters. Taken from: https://stackoverflow.com/a/7732379/1028762
 */
function qs(key) {
    key = key.replace(/[*+?^$.\[\]{}()|\\\/]/g, "\\$&"); // escape RegEx meta chars
    var match = location.search.match(new RegExp("[?&]"+key+"=([^&]+)(&|$)"));
    return match && decodeURIComponent(match[1].replace(/\+/g, " "));
}

var openfile_success = function () {
    AP.require("dialog", function (dialog) {
        dialog.close();
    });
};

var openfile_failed = function (error) {
    console.log('Error: ' + error);
    $(".aui-dialog2-content").loadTemplate($("#error"), {message: error}, {});
};

var merge = function () {
    var src_sha = qs('src_sha'),
        dst_sha = qs('dest_sha'),
        src = {},
        dst = {},
        base;
    src[src_sha] = true;
    dst[dst_sha] = true;

    paginate(qs('commits') + '?include=' + src_sha + '&include=' + dst_sha + '&fields=next,values.hash,values.parents.hash&pagelen=100',
        function (commit) {
            var us, them;

            if (src[commit.hash]) {
                us = src;
                them = dst;
            } else if (dst[commit.hash]) {
                us = dst;
                them = src;
            } else {
                console.log('Broken DAG?');
            }

            for (var i = 0; i < commit.parents.length; i++) {
                var parent = commit.parents[i].hash;
                if (them[parent]) {
                    // this parent is a merge base
                    base = parent;
                    return true;
                } else {
                    us[parent] = true;
                }
            }
        }, function () {
            console.log('Fail');
        }
    );
};
