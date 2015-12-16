# Bitbucket Linky plugin for IntelliJ Platform #

**Bitbucket/Stash References** plugin is now called **Bitbucket Linky**

This is a plugin for [IntelliJ IDEA Platform](https://www.jetbrains.com/idea/plugins/) that provides a handy way to navigate to
[Atlassian Bitbucket](https://www.atlassian.com/software/bitbucket).

It adds following IDE actions for projects hosted on Bitbucket:

* copy Bitbucket link to the selected file or selected lines in the file (`Ctrl+Shift+X,C` on Windows / `Cmd+Shift+X,C` on Mac)
* open selected file or selected lines in the file in Bitbucket in your Browser (`Ctrl+Shift+X,B` on Windows / `Cmd+Shift+X,B` on Mac)
* open selected commit in Bitbucket in your Browser (from the gutter context menu)

Bitbucket Linky supports both **Bitbucket Cloud** and **Bitbucket Server** (formerly known as **Stash**).
                
The plugin uses your project's VCS settings (supports both Git and Mercurial) to build links 
to the repository in Bitbucket, hence no configuration is needed.

#### Please note that this plugin is not officially supported by Atlassian.

## Development

To build the plugin you will need:

* [set up IntelliJ Platform SDK](http://www.jetbrains.org/intellij/sdk/docs/basics/getting_started/setting_up_environment.html)
* add `git4idea` and `hg4idea` plugin jars to the classpath of IntelliJ Platform SDK (plugins are in `IDEA_HOME/plugins` directory)
* create new IDEA project of type `IntelliJ Platform Plugin`
* point it to the directory containing this file
* once the project is opened, mark src directory as `Sources Root`, `test` as `Test Sources Root` and `resources`
  as `Resources Root`
* go to `File -> Project Structure`, select

To run unit tests you will need Mockito library, to set it up:

* go to `File -> Project Structure`, select `Project Settings -> Libraries`
* press `+` above the (empty) list, select `From Maven...`
* a dialog will appear -- search for `org.mockito:mockito-all:1.10.19`
* enable `Download to` checkbox, by default it downloads jar to `/lib` subdirectory which is already in `.gitignore`
* confirm by clicking `Ok` button
* accept adding library to the plugin module
* go to `Project Settings -> Modules`, then open `Dependencies` tab on the right pane
* change Scope for Mockito library to `Test`

To run the plugin:

* go to `Run -> Edit configurations...`
* add new `Plugin` configuration and give it desired name

## License and Copyright

Please see the included `license.txt` file for details

Portions of this code are derived from [Crucible4IDEA](https://github.com/ktisha/Crucible4IDEA/) 
and are copyright (c) 2013-2015 Ekaterina Tuzova (ktisha)
